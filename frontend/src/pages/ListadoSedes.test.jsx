import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { eliminarSede, obtenerSedes } from '../api/sedeApi';
import ListadoSedes from './ListadoSedes';

vi.mock('../api/sedeApi', () => ({
  obtenerSedes: vi.fn(),
  eliminarSede: vi.fn(),
  guardarSede: vi.fn(),
  consultarExistenciaSede: vi.fn(),
  consultarUnicidadSede: vi.fn(),
}));

vi.mock('../api/ciudadApi', () => ({
  obtenerTodasLasCiudades: vi.fn(),
}));

vi.mock('../components/ModalSede', () => ({
  default: ({ isOpen, sedeEditar, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>{sedeEditar ? `Editando ${sedeEditar.id}` : 'Nueva Sede'}</h2>
        <button type="button" onClick={onGuardado}>
          Simular guardado
        </button>
      </div>
    ) : null,
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const esthb = {
  id: 'ESTHB',
  nombre: 'Estadio Hernando Bolaños',
  idCiudad: 'BOG',
  nombreCiudad: 'Bogotá',
  nombrePais: 'Colombia',
};

const estsc = {
  id: 'ESTSC',
  nombre: 'Estadio San Carlos',
  idCiudad: 'MED',
  nombreCiudad: 'Medellín',
  nombrePais: 'Colombia',
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const titulo = () => screen.getByRole('heading', { name: 'Gestión de Sedes' });
const buscador = () =>
  screen.getByPlaceholderText('Buscar por ID, nombre, ciudad o país...');

beforeEach(() => {
  vi.resetAllMocks();
  eliminarSede.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoSedes — carga y estados', () => {
  it('carga la primera página y muestra ID, nombre, ciudad, país y rango', async () => {
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);

    expect(await screen.findByText('Estadio Hernando Bolaños')).toBeInTheDocument();

    expect(titulo()).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'ID' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Nombre' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Ciudad' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'País' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Nueva Sede' })).toBeInTheDocument();
    expect(screen.getByText('ESTHB')).toBeInTheDocument();
    expect(screen.getByText('Bogotá')).toBeInTheDocument();
    expect(screen.getByText('Colombia')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, busqueda: '' }),
    );
  });

  it('muestra el vacío solo cuando el total es cero', async () => {
    obtenerSedes.mockResolvedValue(pagina([], 0, 0, 0));

    renderConSesion(<ListadoSedes />);

    expect(await screen.findByText('No se encontraron sedes')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del estado vacío', async () => {
    obtenerSedes.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoSedes />);

    expect(
      await screen.findByText(
        'No se pudieron cargar las sedes. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('No se encontraron sedes')).not.toBeInTheDocument();
  });

  it('muestra carga y deshabilita los controles', async () => {
    let resolver;
    obtenerSedes.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoSedes />);

    expect(screen.getByText('Cargando sedes...')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();

    await act(async () => {
      resolver(pagina([esthb], 0, 1, 1));
    });

    expect(await screen.findByText('Estadio Hernando Bolaños')).toBeInTheDocument();
  });
});

describe('ListadoSedes — búsqueda y paginación', () => {
  it('aplica debounce de 500 ms, reinicia a página 0 y consulta al servidor', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 30, 3))
      .mockResolvedValueOnce(pagina([esthb], 2, 30, 3))
      .mockResolvedValueOnce(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerSedes).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(buscador(), { target: { value: 'bos' } });
    expect(obtenerSedes).toHaveBeenCalledTimes(2);

    await waitFor(
      () =>
        expect(obtenerSedes).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'bos' }),
        ),
      { timeout: 2000 },
    );
  });

  it('conserva la búsqueda al paginar', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 20, 2))
      .mockResolvedValueOnce(pagina([esthb], 0, 20, 2))
      .mockResolvedValueOnce(pagina([estsc], 1, 20, 2));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.change(buscador(), { target: { value: 'est' } });

    await waitFor(
      () =>
        expect(obtenerSedes).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'est' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1, busqueda: 'est' }),
    );
  });

  it('ignora la respuesta obsoleta de una búsqueda anterior', async () => {
    let resolverVieja;
    let resolverNueva;
    obtenerSedes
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

    renderConSesion(<ListadoSedes />);
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(buscador(), { target: { value: 'san' } });

    await waitFor(() => expect(obtenerSedes).toHaveBeenCalledTimes(2), {
      timeout: 2000,
    });

    await act(async () => {
      resolverNueva(pagina([estsc], 0, 1, 1));
    });
    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();

    await act(async () => {
      resolverVieja(pagina([esthb], 0, 1, 1));
    });

    expect(
      screen.queryByText('Estadio Hernando Bolaños'),
    ).not.toBeInTheDocument();
  });

  it('respeta los límites de navegación', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 20, 2))
      .mockResolvedValueOnce(pagina([estsc], 1, 20, 2));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeEnabled();
    expect(screen.getByRole('button', { name: '1' })).toHaveAttribute(
      'aria-current',
      'page',
    );

    fireEvent.click(screen.getByRole('button', { name: 'Página siguiente' }));

    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Página anterior' })).toBeEnabled();
  });

  it('una consulta normal vacía con total pide la última página', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([], 0, 15, 2))
      .mockResolvedValueOnce(pagina([estsc], 1, 15, 2));

    renderConSesion(<ListadoSedes />);

    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1 }),
    );
  });
});

describe('ListadoSedes — borrado', () => {
  it('muestra ID y nombre en la confirmación, elimina y recarga con la búsqueda', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 2, 1))
      .mockResolvedValueOnce(pagina([esthb], 0, 2, 1))
      .mockResolvedValueOnce(pagina([estsc], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.change(buscador(), { target: { value: 'est' } });
    await waitFor(
      () =>
        expect(obtenerSedes).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'est' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() => expect(eliminarSede).toHaveBeenCalledWith('ESTHB'));
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Estás seguro?',
        text: expect.stringContaining('ESTHB'),
        showCancelButton: true,
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('Estadio Hernando Bolaños'),
      }),
    );

    await waitFor(() =>
      expect(obtenerSedes).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, busqueda: 'est' }),
      ),
    );
    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();
  });

  it('no elimina si el usuario cancela', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(Swal.fire).toHaveBeenCalled());
    expect(eliminarSede).not.toHaveBeenCalled();
  });

  it('bloquea por competencias y conserva la fila', async () => {
    eliminarSede.mockRejectedValue(
      new Error('No se puede eliminar la sede porque tiene competencias asociadas.'),
    );
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No se puede eliminar la sede porque tiene competencias asociadas.',
        'error',
      ),
    );
    expect(screen.getByText('Estadio Hernando Bolaños')).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenCalledTimes(1);
  });

  it('si la sede ya no existe lo informa y recarga sin perder la búsqueda', async () => {
    eliminarSede.mockRejectedValue(
      new Error('No existe una sede con el ID ESTHB.'),
    );
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 1, 1))
      .mockResolvedValueOnce(pagina([esthb], 0, 1, 1))
      .mockResolvedValueOnce(pagina([estsc], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.change(buscador(), { target: { value: 'est' } });
    await waitFor(
      () =>
        expect(obtenerSedes).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'est' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No existe una sede con el ID ESTHB.',
        'error',
      ),
    );
    await waitFor(() =>
      expect(obtenerSedes).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, busqueda: 'est' }),
      ),
    );
    expect(await screen.findByText('Estadio San Carlos')).toBeInTheDocument();
  });

  it('ante un error genérico muestra mensaje y conserva la fila', async () => {
    eliminarSede.mockRejectedValue(new Error('Error 500'));
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error',
        'No se pudo eliminar la sede. Intente nuevamente.',
        'error',
      ),
    );
    expect(screen.getByText('Estadio Hernando Bolaños')).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenCalledTimes(1);
  });

  it('retrocede tras una mutación si la página queda vacía', async () => {
    obtenerSedes
      .mockResolvedValueOnce(pagina([esthb], 0, 2, 2))
      .mockResolvedValueOnce(pagina([estsc], 1, 2, 2))
      .mockResolvedValueOnce(pagina([], 1, 1, 1))
      .mockResolvedValueOnce(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await screen.findByText('Estadio San Carlos');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(eliminarSede).toHaveBeenCalledWith('ESTSC'));
    await waitFor(
      () =>
        expect(obtenerSedes).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0 }),
        ),
      { timeout: 2000 },
    );
    expect(await screen.findByText('Estadio Hernando Bolaños')).toBeInTheDocument();
  });
});

describe('ListadoSedes — modal', () => {
  it('abre el modal de alta y recarga al guardar', async () => {
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByRole('button', { name: 'Nueva Sede' }));
    expect(screen.getByRole('heading', { name: 'Nueva Sede' })).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Simular guardado' }));

    await waitFor(() => expect(obtenerSedes).toHaveBeenCalledTimes(2));
  });

  it('abre el modal de edición con la sede seleccionada', async () => {
    obtenerSedes.mockResolvedValue(pagina([esthb], 0, 1, 1));

    renderConSesion(<ListadoSedes />);
    await screen.findByText('Estadio Hernando Bolaños');

    fireEvent.click(screen.getByTitle('Editar'));

    expect(screen.getByRole('heading', { name: 'Editando ESTHB' })).toBeInTheDocument();
  });
});
