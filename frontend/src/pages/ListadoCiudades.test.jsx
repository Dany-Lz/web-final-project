import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { eliminarCiudad, obtenerCiudades } from '../api/ciudadApi';
import { obtenerPaises } from '../api/paisApi';
import ListadoCiudades from './ListadoCiudades';

vi.mock('../api/ciudadApi', () => ({
  obtenerCiudades: vi.fn(),
  eliminarCiudad: vi.fn(),
  guardarCiudad: vi.fn(),
  consultarExistenciaCiudad: vi.fn(),
  consultarUnicidadCiudad: vi.fn(),
}));

vi.mock('../api/paisApi', () => ({
  obtenerPaises: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const bogota = {
  id: 'BOG',
  nombre: 'Bogotá',
  idPais: 'COL',
  nombrePais: 'Colombia',
};

const medellin = {
  id: 'MED',
  nombre: 'Medellín',
  idPais: 'COL',
  nombrePais: 'Colombia',
};

const mexico = {
  id: 'MEX',
  nombre: 'Ciudad de México',
  idPais: 'MEX',
  nombrePais: 'México',
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const titulo = () => screen.getByRole('heading', { name: 'Gestión de Ciudades' });
const buscador = () => screen.getByPlaceholderText('Buscar por ID, nombre o país...');

beforeEach(() => {
  vi.resetAllMocks();
  obtenerPaises.mockResolvedValue([]);
  eliminarCiudad.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoCiudades — carga y estados', () => {
  it('carga la primera página y muestra la tabla con ID, nombre y país', async () => {
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);

    expect(await screen.findByText('Bogotá')).toBeInTheDocument();

    expect(titulo()).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'ID' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Nombre' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'País' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Nueva Ciudad' })).toBeInTheDocument();
    expect(screen.getByText('BOG')).toBeInTheDocument();
    expect(screen.getByText('Colombia')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
    expect(obtenerCiudades).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, busqueda: '' }),
    );
  });

  it('muestra el estado vacío cuando no hay ciudades', async () => {
    obtenerCiudades.mockResolvedValue(pagina([], 0, 0, 0));

    renderConSesion(<ListadoCiudades />);

    expect(
      await screen.findByText('No se encontraron ciudades.'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del estado vacío', async () => {
    obtenerCiudades.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoCiudades />);

    expect(
      await screen.findByText(
        'No se pudieron cargar las ciudades. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.queryByText('No se encontraron ciudades.'),
    ).not.toBeInTheDocument();
  });

  it('muestra un aviso cuando la página no trae registros pero hay total', async () => {
    obtenerCiudades.mockResolvedValue(pagina([], 0, 15, 2));

    renderConSesion(<ListadoCiudades />);

    expect(
      await screen.findByText('No hay ciudades en esta página.'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–10 de 15')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: '2' })).toBeInTheDocument();
  });
});

describe('ListadoCiudades — búsqueda y paginación', () => {
  it('aplica el debounce, conserva la búsqueda al navegar y usa el servidor', async () => {
    obtenerCiudades
      .mockResolvedValueOnce(pagina([bogota], 0, 20, 2))
      .mockResolvedValueOnce(pagina([bogota], 0, 20, 2))
      .mockResolvedValueOnce(pagina([medellin], 1, 20, 2));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.change(buscador(), { target: { value: 'bog' } });
    expect(buscador().value).toBe('bog');
    expect(obtenerCiudades).toHaveBeenCalledTimes(1);

    await waitFor(
      () =>
        expect(obtenerCiudades).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'bog' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    expect(await screen.findByText('Medellín')).toBeInTheDocument();
    expect(obtenerCiudades).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1, busqueda: 'bog' }),
    );
  });

  it('reinicia a la página 0 al aplicar la búsqueda', async () => {
    obtenerCiudades
      .mockResolvedValueOnce(pagina([bogota], 0, 30, 3))
      .mockResolvedValueOnce(pagina([bogota], 2, 30, 3))
      .mockResolvedValueOnce(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerCiudades).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(buscador(), { target: { value: 'bog' } });

    await waitFor(
      () =>
        expect(obtenerCiudades).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'bog' }),
        ),
      { timeout: 2000 },
    );
  });

  it('ignora la respuesta obsoleta de una búsqueda anterior', async () => {
    let resolverVieja;
    let resolverNueva;
    obtenerCiudades
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            resolverVieja = resolve;
          }),
      )
      .mockImplementationOnce(
        () =>
          new Promise((resolve) => {
            resolverNueva = resolve;
          }),
      );

    renderConSesion(<ListadoCiudades />);
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(buscador(), { target: { value: 'med' } });

    await waitFor(() => expect(obtenerCiudades).toHaveBeenCalledTimes(2), {
      timeout: 2000,
    });

    await act(async () => {
      resolverNueva(pagina([medellin], 0, 1, 1));
    });
    expect(await screen.findByText('Medellín')).toBeInTheDocument();

    await act(async () => {
      resolverVieja(pagina([bogota], 0, 1, 1));
    });

    expect(screen.queryByText('Bogotá')).not.toBeInTheDocument();
  });

  it('respeta los límites de navegación entre páginas', async () => {
    obtenerCiudades
      .mockResolvedValueOnce(pagina([bogota], 0, 20, 2))
      .mockResolvedValueOnce(pagina([medellin], 1, 20, 2));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeEnabled();
    expect(screen.getByRole('button', { name: '1' })).toHaveAttribute(
      'aria-current',
      'page',
    );

    fireEvent.click(screen.getByRole('button', { name: 'Página siguiente' }));

    expect(await screen.findByText('Medellín')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeEnabled();
    expect(screen.getByRole('button', { name: '2' })).toHaveAttribute(
      'aria-current',
      'page',
    );
  });

  it('muestra el estado de carga y deshabilita los controles', async () => {
    let resolver;
    obtenerCiudades.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoCiudades />);

    expect(screen.getByText('Cargando ciudades...')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();

    await act(async () => {
      resolver(pagina([bogota], 0, 1, 1));
    });

    expect(await screen.findByText('Bogotá')).toBeInTheDocument();
  });
});

describe('ListadoCiudades — borrado', () => {
  it('pide confirmación, elimina y recarga el listado', async () => {
    obtenerCiudades
      .mockResolvedValueOnce(pagina([bogota, mexico], 0, 2, 1))
      .mockResolvedValueOnce(pagina([mexico], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() => expect(eliminarCiudad).toHaveBeenCalledWith('BOG'));
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Estás seguro?',
        showCancelButton: true,
      }),
    );
    await waitFor(() => expect(obtenerCiudades).toHaveBeenCalledTimes(2));
    await waitFor(() =>
      expect(screen.queryByText('Bogotá')).not.toBeInTheDocument(),
    );
    expect(screen.getByText('Ciudad de México')).toBeInTheDocument();
  });

  it('no elimina si el usuario cancela la confirmación', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(Swal.fire).toHaveBeenCalled());
    expect(eliminarCiudad).not.toHaveBeenCalled();
  });

  it('muestra el mensaje de sedes asociadas al bloquear el borrado', async () => {
    eliminarCiudad.mockRejectedValue(
      new Error('No se puede eliminar la ciudad porque tiene sedes asociadas.'),
    );
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No se puede eliminar la ciudad porque tiene sedes asociadas.',
        'error',
      ),
    );
    expect(screen.getByText('Bogotá')).toBeInTheDocument();
  });

  it('muestra el mensaje del servidor cuando la ciudad ya no existe', async () => {
    eliminarCiudad.mockRejectedValue(
      new Error('No existe una ciudad con el ID BOG.'),
    );
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No existe una ciudad con el ID BOG.',
        'error',
      ),
    );
  });

  it('retrocede a la página anterior al eliminar el último elemento', async () => {
    obtenerCiudades
      .mockResolvedValueOnce(pagina([bogota], 0, 2, 2))
      .mockResolvedValueOnce(pagina([medellin], 1, 2, 2))
      .mockResolvedValueOnce(pagina([], 1, 1, 1))
      .mockResolvedValueOnce(pagina([bogota], 0, 1, 1));
    eliminarCiudad.mockResolvedValue(true);

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await screen.findByText('Medellín');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(eliminarCiudad).toHaveBeenCalledWith('MED'));
    await waitFor(
      () =>
        expect(obtenerCiudades).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0 }),
        ),
      { timeout: 2000 },
    );
  });
});

describe('ListadoCiudades — modal', () => {
  it('abre el modal de alta', async () => {
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByRole('button', { name: 'Nueva Ciudad' }));

    expect(
      screen.getByRole('heading', { name: 'Nueva Ciudad' }),
    ).toBeInTheDocument();
  });

  it('abre el modal de edición con el ID de solo lectura', async () => {
    obtenerCiudades.mockResolvedValue(pagina([bogota], 0, 1, 1));

    renderConSesion(<ListadoCiudades />);
    await screen.findByText('Bogotá');

    fireEvent.click(screen.getByTitle('Editar'));

    expect(
      screen.getByRole('heading', { name: 'Editar Ciudad' }),
    ).toBeInTheDocument();
    const idInput = document.querySelector('[name="id"]');
    expect(idInput).toBeDisabled();
    expect(idInput.value).toBe('BOG');
  });
});
