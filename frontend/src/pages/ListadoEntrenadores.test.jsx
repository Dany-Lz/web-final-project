import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  eliminarEntrenador,
  obtenerEntrenador,
  obtenerEntrenadores,
} from '../api/entrenadorApi';
import ListadoEntrenadores from './ListadoEntrenadores';

vi.mock('../api/entrenadorApi', () => ({
  obtenerEntrenadores: vi.fn(),
  obtenerEntrenador: vi.fn(),
  eliminarEntrenador: vi.fn(),
  guardarEntrenador: vi.fn(),
  consultarExistenciaEntrenador: vi.fn(),
}));

vi.mock('../components/ModalEntrenador', () => ({
  default: ({ isOpen, entrenadorEditar, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>
          {entrenadorEditar
            ? `Editando ${entrenadorEditar.ci}`
            : 'Nuevo Entrenador'}
        </h2>
        <button type="button" onClick={onGuardado}>
          Simular guardado
        </button>
      </div>
    ) : null,
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const ana = {
  ci: '75031000001',
  nombre: 'Ana',
  apellidos: 'Pérez',
  direccion: 'Calle 1',
  inscripcionesAsociadas: 2,
};

const luis = {
  ci: '80122500002',
  nombre: 'Luis',
  apellidos: 'Gómez',
  direccion: null,
  inscripcionesAsociadas: 0,
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const titulo = () =>
  screen.getByRole('heading', { name: 'Gestión de Entrenadores' });
const buscador = () =>
  screen.getByPlaceholderText('Buscar por CI, nombre o apellidos...');
const MENSAJE_GENERICO =
  'No se pudo completar la operación. Intente nuevamente.';

beforeEach(() => {
  vi.resetAllMocks();
  eliminarEntrenador.mockResolvedValue(true);
  obtenerEntrenador.mockImplementation((ci) =>
    Promise.resolve(ci === luis.ci ? luis : ana),
  );
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoEntrenadores — carga y estados', () => {
  it('carga la primera página y muestra la tabla con el rango', async () => {
    obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);

    expect(await screen.findByText('Ana')).toBeInTheDocument();

    expect(titulo()).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'CI' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Nombre' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Apellidos' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Dirección' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Nuevo Entrenador' }),
    ).toBeInTheDocument();
    expect(screen.getByText('75031000001')).toBeInTheDocument();
    expect(screen.getByText('Pérez')).toBeInTheDocument();
    expect(screen.getByText('Calle 1')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
    expect(obtenerEntrenadores).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, busqueda: '' }),
    );
  });

  it('muestra un guion cuando la dirección está ausente', async () => {
    obtenerEntrenadores.mockResolvedValue(pagina([luis], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);

    expect(await screen.findByText('Luis')).toBeInTheDocument();
    expect(screen.getByText('---')).toBeInTheDocument();
  });

  it('muestra el vacío solo cuando el total es cero', async () => {
    obtenerEntrenadores.mockResolvedValue(pagina([], 0, 0, 0));

    renderConSesion(<ListadoEntrenadores />);

    expect(
      await screen.findByText('No se encontraron entrenadores'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error en español distinto del vacío', async () => {
    obtenerEntrenadores.mockRejectedValue(
      new Error('No se pudo conectar con el servidor.'),
    );

    renderConSesion(<ListadoEntrenadores />);

    expect(
      await screen.findByText(
        'No se pudieron cargar los entrenadores. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.queryByText('No se encontraron entrenadores'),
    ).not.toBeInTheDocument();
  });

  it('muestra carga y deshabilita los controles de paginación', async () => {
    let resolver;
    obtenerEntrenadores.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoEntrenadores />);

    expect(screen.getByText('Cargando entrenadores...')).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página anterior' }),
    ).toBeDisabled();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();

    await act(async () => {
      resolver(pagina([ana], 0, 1, 1));
    });

    expect(await screen.findByText('Ana')).toBeInTheDocument();
  });
});

describe('ListadoEntrenadores — búsqueda y paginación', () => {
  it('aplica debounce de 500 ms, reinicia a página 0 y consulta', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 30, 3))
      .mockResolvedValueOnce(pagina([ana], 2, 30, 3))
      .mockResolvedValueOnce(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(buscador(), { target: { value: 'Pérez' } });
    expect(obtenerEntrenadores).toHaveBeenCalledTimes(2);

    await waitFor(
      () =>
        expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'Pérez' }),
        ),
      { timeout: 2000 },
    );
  });

  it('conserva la búsqueda al cambiar de página', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 20, 2))
      .mockResolvedValueOnce(pagina([ana], 0, 20, 2))
      .mockResolvedValueOnce(pagina([luis], 1, 20, 2));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.change(buscador(), { target: { value: 'pe' } });
    await waitFor(
      () =>
        expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'pe' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    expect(await screen.findByText('Luis')).toBeInTheDocument();
    expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1, busqueda: 'pe' }),
    );
  });

  it('ignora la respuesta obsoleta de una búsqueda anterior', async () => {
    let resolverVieja;
    let resolverNueva;
    obtenerEntrenadores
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

    renderConSesion(<ListadoEntrenadores />);
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(buscador(), { target: { value: 'go' } });

    await waitFor(() => expect(obtenerEntrenadores).toHaveBeenCalledTimes(2), {
      timeout: 2000,
    });

    await act(async () => {
      resolverNueva(pagina([luis], 0, 1, 1));
    });
    expect(await screen.findByText('Luis')).toBeInTheDocument();

    await act(async () => {
      resolverVieja(pagina([ana], 0, 1, 1));
    });

    expect(screen.queryByText('Ana')).not.toBeInTheDocument();
  });

  it('respeta los límites de navegación', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 20, 2))
      .mockResolvedValueOnce(pagina([luis], 1, 20, 2));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    expect(
      screen.getByRole('button', { name: 'Página anterior' }),
    ).toBeDisabled();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeEnabled();
    expect(screen.getByRole('button', { name: '1' })).toHaveAttribute(
      'aria-current',
      'page',
    );

    fireEvent.click(screen.getByRole('button', { name: 'Página siguiente' }));

    expect(await screen.findByText('Luis')).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();
    expect(
      screen.getByRole('button', { name: 'Página anterior' }),
    ).toBeEnabled();
  });

  it('una consulta normal vacía con total pide la última página', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([], 0, 15, 2))
      .mockResolvedValueOnce(pagina([luis], 1, 15, 2));

    renderConSesion(<ListadoEntrenadores />);

    expect(await screen.findByText('Luis')).toBeInTheDocument();
    expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1 }),
    );
  });
});

describe('ListadoEntrenadores — borrado', () => {
  it('confirma con CI, nombre, apellidos y conteo; elimina y recarga con la búsqueda', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 2, 1))
      .mockResolvedValueOnce(pagina([ana], 0, 2, 1))
      .mockResolvedValueOnce(pagina([luis], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.change(buscador(), { target: { value: 'pe' } });
    await waitFor(
      () =>
        expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'pe' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() => expect(obtenerEntrenador).toHaveBeenCalledWith(ana.ci));
    await waitFor(() => expect(eliminarEntrenador).toHaveBeenCalledWith(ana.ci));
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Estás seguro?',
        text: expect.stringContaining('75031000001'),
        showCancelButton: true,
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('Ana'),
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('Pérez'),
      }),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        text: expect.stringContaining('2 inscripciones'),
      }),
    );

    await waitFor(() =>
      expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, busqueda: 'pe' }),
      ),
    );
    expect(await screen.findByText('Luis')).toBeInTheDocument();
  });

  it('no elimina si el usuario cancela', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });
    obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(Swal.fire).toHaveBeenCalled());
    expect(eliminarEntrenador).not.toHaveBeenCalled();
  });

  it('ante un 404 informa y recarga conservando la búsqueda', async () => {
    eliminarEntrenador.mockRejectedValue(
      new Error('No existe un entrenador con el CI 75031000001.'),
    );
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 1, 1))
      .mockResolvedValueOnce(pagina([ana], 0, 1, 1))
      .mockResolvedValueOnce(pagina([luis], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.change(buscador(), { target: { value: 'pe' } });
    await waitFor(
      () =>
        expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'pe' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No existe un entrenador con el CI 75031000001.',
        'error',
      ),
    );
    await waitFor(() =>
      expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, busqueda: 'pe' }),
      ),
    );
    expect(await screen.findByText('Luis')).toBeInTheDocument();
  });

  it.each([
    ['red', new Error('No se pudo conectar con el servidor.')],
    ['500', new Error('Ocurrió un error inesperado en el servidor.')],
  ])(
    'ante un error de %s muestra un mensaje genérico y conserva la fila',
    async (_tipo, error) => {
      eliminarEntrenador.mockRejectedValue(error);
      obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

      renderConSesion(<ListadoEntrenadores />);
      await screen.findByText('Ana');

      fireEvent.click(screen.getByTitle('Eliminar'));

      await waitFor(() =>
        expect(Swal.fire).toHaveBeenCalledWith('Error', MENSAJE_GENERICO, 'error'),
      );
      expect(screen.getByText('Ana')).toBeInTheDocument();
      expect(obtenerEntrenadores).toHaveBeenCalledTimes(1);
    },
  );

  it('si falla la consulta del detalle no elimina y conserva la fila', async () => {
    obtenerEntrenador.mockRejectedValue(
      new Error('No se pudo conectar con el servidor.'),
    );
    obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith('Error', MENSAJE_GENERICO, 'error'),
    );
    expect(eliminarEntrenador).not.toHaveBeenCalled();
    expect(screen.getByText('Ana')).toBeInTheDocument();
  });

  it('retrocede tras una mutación si la página queda vacía con total mayor que cero', async () => {
    obtenerEntrenadores
      .mockResolvedValueOnce(pagina([ana], 0, 2, 2))
      .mockResolvedValueOnce(pagina([luis], 1, 2, 2))
      .mockResolvedValueOnce(pagina([], 1, 1, 1))
      .mockResolvedValueOnce(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await screen.findByText('Luis');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(eliminarEntrenador).toHaveBeenCalledWith(luis.ci));
    await waitFor(
      () =>
        expect(obtenerEntrenadores).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0 }),
        ),
      { timeout: 2000 },
    );
    expect(await screen.findByText('Ana')).toBeInTheDocument();
  });
});

describe('ListadoEntrenadores — modal', () => {
  it('abre el modal de alta y recarga al guardar', async () => {
    obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByRole('button', { name: 'Nuevo Entrenador' }));
    expect(
      screen.getByRole('heading', { name: 'Nuevo Entrenador' }),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Simular guardado' }));

    await waitFor(() => expect(obtenerEntrenadores).toHaveBeenCalledTimes(2));
  });

  it('abre el modal de edición con el entrenador seleccionado', async () => {
    obtenerEntrenadores.mockResolvedValue(pagina([ana], 0, 1, 1));

    renderConSesion(<ListadoEntrenadores />);
    await screen.findByText('Ana');

    fireEvent.click(screen.getByTitle('Editar'));

    expect(
      screen.getByRole('heading', { name: `Editando ${ana.ci}` }),
    ).toBeInTheDocument();
  });
});
