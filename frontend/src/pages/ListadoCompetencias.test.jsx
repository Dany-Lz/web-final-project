import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  cambiarEstadoCompetencia,
  eliminarCompetencia,
  obtenerCompetencia,
  obtenerCompetencias,
} from '../api/competenciaApi';
import ListadoCompetencias from './ListadoCompetencias';

vi.mock('../api/competenciaApi', () => ({
  obtenerCompetencias: vi.fn(),
  obtenerCompetencia: vi.fn(),
  cambiarEstadoCompetencia: vi.fn(),
  eliminarCompetencia: vi.fn(),
}));

vi.mock('../components/ModalCompetencia', () => ({
  default: ({ isOpen, competenciaEditar, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>
          {competenciaEditar
            ? `Editando ${competenciaEditar.id}`
            : 'Nueva Competencia'}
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

const programada = {
  id: 'C001',
  nombre: 'Maratón de Bogotá',
  estado: 'Programada',
  fechaInicio: '2026-08-15',
  fechaFin: '2026-08-16',
  idSede: 'EST',
  nombreSede: 'Estadio El Campín',
  idCiudad: 'BOG',
  nombreCiudad: 'Bogotá',
};

const enCurso = {
  id: 'C002',
  nombre: 'Copa de Atletismo',
  estado: 'En curso',
  fechaInicio: '2026-09-01',
  fechaFin: '2026-09-02',
  idSede: 'COL',
  nombreSede: 'Coliseo El Pueblo',
  idCiudad: 'CALI',
  nombreCiudad: 'Cali',
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const titulo = () =>
  screen.getByRole('heading', { name: 'Gestión de Competencias' });
const buscador = () =>
  screen.getByPlaceholderText('Buscar por nombre, sede o ciudad...');
const filtroEstado = () => screen.getByLabelText('Filtrar por estado');

beforeEach(() => {
  vi.resetAllMocks();
  obtenerCompetencias.mockResolvedValue(pagina([], 0, 0, 0));
  obtenerCompetencia.mockResolvedValue(programada);
  cambiarEstadoCompetencia.mockResolvedValue({
    ...programada,
    estado: 'En curso',
  });
  eliminarCompetencia.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoCompetencias — carga y estados', () => {
  it('carga la primera página y muestra columnas, fechas y rango', async () => {
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);

    expect(await screen.findByText('Maratón de Bogotá')).toBeInTheDocument();

    expect(titulo()).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Nueva Competencia' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Código' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Nombre' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Estado' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Inicio' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Fin previsto' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Sede' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Ciudad' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Acciones' }),
    ).toBeInTheDocument();
    expect(screen.getByText('C001')).toBeInTheDocument();
    expect(screen.getByText('15/08/2026')).toBeInTheDocument();
    expect(screen.getByText('16/08/2026')).toBeInTheDocument();
    expect(
      screen.getByText('Programada', { selector: 'span.badge' }),
    ).toBeInTheDocument();
    expect(screen.getByText('Estadio El Campín')).toBeInTheDocument();
    expect(screen.getByText('Bogotá')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
    expect(obtenerCompetencias).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, busqueda: '', estado: '' }),
    );
    expect(
      screen.getByRole('option', { name: 'Todas' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Programada' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'En curso' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Finalizada' }),
    ).toBeInTheDocument();
  });

  it('muestra el vacío solo cuando el total es cero', async () => {
    obtenerCompetencias.mockResolvedValue(pagina([], 0, 0, 0));

    renderConSesion(<ListadoCompetencias />);

    expect(
      await screen.findByText('No se encontraron competencias'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del estado vacío', async () => {
    obtenerCompetencias.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoCompetencias />);

    expect(
      await screen.findByText(
        'No se pudieron cargar las competencias. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.queryByText('No se encontraron competencias'),
    ).not.toBeInTheDocument();
  });

  it('muestra carga y deshabilita los controles de paginación', async () => {
    let resolver;
    obtenerCompetencias.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoCompetencias />);

    expect(
      screen.getByText('Cargando competencias...'),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();

    await act(async () => {
      resolver(pagina([programada], 0, 1, 1));
    });

    expect(await screen.findByText('Maratón de Bogotá')).toBeInTheDocument();
  });
});

describe('ListadoCompetencias — búsqueda, filtro y paginación', () => {
  it('aplica debounce de 500 ms, reinicia a página 0 y consulta al servidor', async () => {
    obtenerCompetencias
      .mockResolvedValueOnce(pagina([programada], 0, 30, 3))
      .mockResolvedValueOnce(pagina([programada], 2, 30, 3))
      .mockResolvedValueOnce(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(buscador(), { target: { value: 'mar' } });
    expect(obtenerCompetencias).toHaveBeenCalledTimes(2);

    await waitFor(
      () =>
        expect(obtenerCompetencias).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'mar' }),
        ),
      { timeout: 2000 },
    );
  });

  it('el filtro de estado reinicia a página 0 y consulta con el filtro', async () => {
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 30, 3));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(filtroEstado(), { target: { value: 'En curso' } });

    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, estado: 'En curso' }),
      ),
    );
  });

  it('conserva búsqueda y filtro al cambiar de página', async () => {
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 20, 2));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.change(buscador(), { target: { value: 'mar' } });
    await waitFor(
      () =>
        expect(obtenerCompetencias).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'mar' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.change(filtroEstado(), { target: { value: 'Programada' } });
    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({ estado: 'Programada' }),
      ),
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({
          page: 1,
          busqueda: 'mar',
          estado: 'Programada',
        }),
      ),
    );
  });

  it('ignora la respuesta obsoleta de una búsqueda anterior', async () => {
    let resolverVieja;
    let resolverNueva;
    obtenerCompetencias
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

    renderConSesion(<ListadoCompetencias />);
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(buscador(), { target: { value: 'copa' } });

    await waitFor(() => expect(obtenerCompetencias).toHaveBeenCalledTimes(2), {
      timeout: 2000,
    });

    await act(async () => {
      resolverNueva(pagina([enCurso], 0, 1, 1));
    });
    expect(await screen.findByText('Copa de Atletismo')).toBeInTheDocument();

    await act(async () => {
      resolverVieja(pagina([programada], 0, 1, 1));
    });

    expect(
      screen.queryByText('Maratón de Bogotá'),
    ).not.toBeInTheDocument();
  });

  it('respeta los límites de navegación', async () => {
    obtenerCompetencias
      .mockResolvedValueOnce(pagina([programada], 0, 20, 2))
      .mockResolvedValueOnce(pagina([enCurso], 1, 20, 2));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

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

    expect(await screen.findByText('Copa de Atletismo')).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();
    expect(
      screen.getByRole('button', { name: 'Página anterior' }),
    ).toBeEnabled();
  });
});

describe('ListadoCompetencias — acciones de estado', () => {
  it('muestra Iniciar, Finalizar o ninguna según el estado', async () => {
    const finalizada = {
      ...programada,
      id: 'C003',
      nombre: 'Carrera Final',
      estado: 'Finalizada',
    };
    obtenerCompetencias.mockResolvedValue(
      pagina([programada, enCurso, finalizada], 0, 3, 1),
    );

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    expect(screen.getByRole('button', { name: 'Iniciar' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Finalizar' })).toBeInTheDocument();
    expect(screen.getAllByTitle('Editar')).toHaveLength(3);
  });

  it('pide confirmación y no cambia nada si se cancela', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByRole('button', { name: 'Iniciar' }));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        expect.objectContaining({
          title: '¿Iniciar competencia?',
          showCancelButton: true,
        }),
      ),
    );
    expect(cambiarEstadoCompetencia).not.toHaveBeenCalled();
  });

  it('al confirmar avanza el estado, muestra éxito y recarga conservando filtros', async () => {
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 20, 2));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.change(buscador(), { target: { value: 'mar' } });
    await waitFor(
      () =>
        expect(obtenerCompetencias).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'mar' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.change(filtroEstado(), { target: { value: 'Programada' } });
    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({ estado: 'Programada' }),
      ),
    );

    fireEvent.click(screen.getByRole('button', { name: 'Iniciar' }));

    await waitFor(() =>
      expect(cambiarEstadoCompetencia).toHaveBeenCalledWith('C001', 'En curso'),
    );
    await waitFor(() =>
      expect(obtenerCompetencias).toHaveBeenLastCalledWith(
        expect.objectContaining({
          page: 0,
          busqueda: 'mar',
          estado: 'Programada',
        }),
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Actualizado!',
      'La competencia pasó a "En curso".',
      'success',
    );
  });

  it('un fallo de la transición conserva el estado mostrado y avisa', async () => {
    const mensaje =
      'La transición de estado solicitada no está permitida.';
    cambiarEstadoCompetencia.mockRejectedValue(new Error(mensaje));
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByRole('button', { name: 'Iniciar' }));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith('Error', mensaje, 'error'),
    );
    expect(
      screen.getByText('Programada', { selector: 'span.badge' }),
    ).toBeInTheDocument();
    expect(obtenerCompetencias).toHaveBeenCalledTimes(1);
  });

  it('retrocede tras una mutación si la página queda vacía', async () => {
    obtenerCompetencias
      .mockResolvedValueOnce(pagina([programada], 0, 2, 2))
      .mockResolvedValueOnce(pagina([enCurso], 1, 2, 2))
      .mockResolvedValueOnce(pagina([], 1, 1, 1))
      .mockResolvedValueOnce(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await screen.findByText('Copa de Atletismo');

    fireEvent.click(screen.getByRole('button', { name: 'Finalizar' }));

    await waitFor(() =>
      expect(cambiarEstadoCompetencia).toHaveBeenCalledWith(
        'C002',
        'Finalizada',
      ),
    );
    await waitFor(
      () =>
        expect(obtenerCompetencias).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0 }),
        ),
      { timeout: 2000 },
    );
    expect(await screen.findByText('Maratón de Bogotá')).toBeInTheDocument();
  });

  it('una consulta normal vacía con total pide la última página', async () => {
    obtenerCompetencias
      .mockResolvedValueOnce(pagina([], 0, 15, 2))
      .mockResolvedValueOnce(pagina([enCurso], 1, 15, 2));

    renderConSesion(<ListadoCompetencias />);

    expect(await screen.findByText('Copa de Atletismo')).toBeInTheDocument();
    expect(obtenerCompetencias).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1 }),
    );
  });
});

describe('ListadoCompetencias — eliminación', () => {
  it('muestra código, nombre, sede, ciudad e inscripciones en la confirmación', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });
    obtenerCompetencia.mockResolvedValue({
      ...programada,
      inscripcionesAsociadas: 0,
    });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        expect.objectContaining({
          title: '¿Eliminar competencia?',
          showCancelButton: true,
        }),
      ),
    );
    const opciones = Swal.fire.mock.calls.at(-1)[0];
    expect(opciones.text).toContain('C001');
    expect(opciones.text).toContain('Maratón de Bogotá');
    expect(opciones.text).toContain('Estadio El Campín');
    expect(opciones.text).toContain('Bogotá');
    expect(opciones.text).toContain('0');
    expect(eliminarCompetencia).not.toHaveBeenCalled();
  });

  it('bloquea el borrado si hay inscripciones y no envía DELETE', async () => {
    obtenerCompetencia.mockResolvedValue({
      ...programada,
      inscripcionesAsociadas: 3,
    });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'No se puede eliminar',
        expect.stringContaining('3'),
        'warning',
      ),
    );
    expect(eliminarCompetencia).not.toHaveBeenCalled();
  });

  it('elimina una competencia sin inscripciones y recarga', async () => {
    obtenerCompetencia.mockResolvedValue({
      ...programada,
      inscripcionesAsociadas: 0,
    });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(eliminarCompetencia).toHaveBeenCalledWith('C001'),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Eliminada!',
      'La competencia fue eliminada correctamente.',
      'success',
    );
    await waitFor(() => expect(obtenerCompetencias).toHaveBeenCalledTimes(2));
  });

  it('si ya no existe informa y recarga', async () => {
    obtenerCompetencia.mockResolvedValue({
      ...programada,
      inscripcionesAsociadas: 0,
    });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));
    const error = new Error('La competencia ya no existe.');
    error.status = 404;
    eliminarCompetencia.mockRejectedValue(error);

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error',
        'La competencia ya no existe.',
        'error',
      ),
    );
    await waitFor(() => expect(obtenerCompetencias).toHaveBeenCalledTimes(2));
  });

  it('ante red o 500 conserva la fila y muestra un mensaje genérico', async () => {
    obtenerCompetencia.mockResolvedValue({
      ...programada,
      inscripcionesAsociadas: 0,
    });
    obtenerCompetencias.mockResolvedValue(pagina([programada], 0, 1, 1));
    eliminarCompetencia.mockRejectedValue(
      new Error('Ocurrió un error inesperado en el servidor.'),
    );

    renderConSesion(<ListadoCompetencias />);
    await screen.findByText('Maratón de Bogotá');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error',
        'Ocurrió un error inesperado en el servidor.',
        'error',
      ),
    );
    expect(screen.getByText('Maratón de Bogotá')).toBeInTheDocument();
    expect(obtenerCompetencias).toHaveBeenCalledTimes(1);
  });
});
