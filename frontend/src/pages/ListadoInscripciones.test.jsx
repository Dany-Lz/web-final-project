import { act, fireEvent, screen, waitFor } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  eliminarInscripcion,
  obtenerInscripcion,
  obtenerInscripciones,
} from '../api/inscripcionApi';
import { obtenerTodasLasCompetencias } from '../api/competenciaApi';
import ListadoInscripciones from './ListadoInscripciones';

vi.mock('../api/inscripcionApi', () => ({
  obtenerInscripciones: vi.fn(),
  obtenerInscripcion: vi.fn(),
  eliminarInscripcion: vi.fn(),
}));

vi.mock('../api/competenciaApi', () => ({
  obtenerTodasLasCompetencias: vi.fn(),
}));

vi.mock('../components/ModalInscripcion', () => ({
  default: ({ isOpen, inscripcionEditar, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>
          {inscripcionEditar
            ? `Editando ${inscripcionEditar.idAtleta}`
            : 'Nueva Inscripción'}
        </h2>
        <button type="button" onClick={onGuardado}>
          Simular guardado
        </button>
      </div>
    ) : null,
}));

vi.mock('../components/ModalMarca', () => ({
  default: ({ isOpen, inscripcion, onGuardado }) =>
    isOpen ? (
      <div>
        <h2>Añadir marca</h2>
        <p>{`${inscripcion.nombreAtleta} (${inscripcion.idAtleta})`}</p>
        <p>{`${inscripcion.nombreComp} (${inscripcion.estadoComp})`}</p>
        <button type="button" onClick={onGuardado}>
          Simular guardado marca
        </button>
      </div>
    ) : null,
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const competencia = {
  id: 'C004',
  nombre: 'Torneo Apertura',
  estado: 'En curso',
  fechaInicio: '2026-10-01',
  fechaFin: '2026-10-10',
};

const inscripcion = {
  idAtleta: '95051200123',
  nombreAtleta: 'Juan Pérez Rodríguez',
  idComp: 'C004',
  nombreComp: 'Torneo Apertura',
  estadoComp: 'En curso',
  fechaInicioInsc: '2026-10-05',
  fechaFinReal: '2026-10-06',
  resultado: 'Ganador',
  estaCompleta: true,
  cantMedallas: 2,
  ciEntrenador: '75031000001',
  nombreEntrenador: 'Pedro Entrenador',
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

const titulo = () =>
  screen.getByRole('heading', { name: 'Gestión de Inscripciones' });
const buscador = () =>
  screen.getByPlaceholderText('Buscar por atleta o CI...');

beforeEach(() => {
  vi.resetAllMocks();
  obtenerInscripciones.mockResolvedValue(pagina([], 0, 0, 0));
  obtenerTodasLasCompetencias.mockResolvedValue([competencia]);
  obtenerInscripcion.mockResolvedValue({
    ...inscripcion,
    marcasAsociadas: 0,
  });
  eliminarInscripcion.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoInscripciones — carga y estados', () => {
  it('carga la página 0 con 10 registros y muestra la tabla completa', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);

    expect(await screen.findByText('Juan Pérez Rodríguez')).toBeInTheDocument();

    expect(titulo()).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Nueva Inscripción' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Atleta' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Competencia' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Fecha de inicio' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Fecha de fin real' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Resultado' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Medallas' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Completada' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Entrenador' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Acciones' }),
    ).toBeInTheDocument();

    expect(screen.getByText('95051200123')).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Ganador' })).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: '2' })).toBeInTheDocument();
    expect(screen.getByText('05/10/2026')).toBeInTheDocument();
    expect(screen.getByText('06/10/2026')).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Sí' })).toBeInTheDocument();
    expect(screen.getByText('Pedro Entrenador')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();

    expect(obtenerInscripciones).toHaveBeenCalledWith(
      expect.objectContaining({
        page: 0,
        size: 10,
        busqueda: '',
        idComp: '',
        estadoComp: '',
        completada: '',
      }),
    );
    expect(obtenerInscripciones.mock.calls[0][0]).not.toHaveProperty(
      'resultado',
    );
    expect(
      screen.queryByLabelText('Filtrar por resultado'),
    ).not.toBeInTheDocument();
    expect(
      screen.getByLabelText('Filtrar por finalización'),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole('option', { name: 'Torneo Apertura' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Todas las inscripciones' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Completadas' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Pendientes' }),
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

  it('muestra vacío cuando el total es cero', async () => {
    renderConSesion(<ListadoInscripciones />);

    expect(
      await screen.findByText('No se encontraron inscripciones'),
    ).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del vacío', async () => {
    obtenerInscripciones.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoInscripciones />);

    expect(
      await screen.findByText(
        'No se pudieron cargar las inscripciones. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.queryByText('No se encontraron inscripciones'),
    ).not.toBeInTheDocument();
  });

  it('muestra carga y deshabilita la paginación', async () => {
    let resolver;
    obtenerInscripciones.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoInscripciones />);

    expect(
      screen.getByText('Cargando inscripciones...'),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Página siguiente' }),
    ).toBeDisabled();

    await act(async () => {
      resolver(pagina([inscripcion], 0, 1, 1));
    });

    expect(
      await screen.findByText('Juan Pérez Rodríguez'),
    ).toBeInTheDocument();
  });
});

describe('ListadoInscripciones — búsqueda, filtros y paginación', () => {
  it('aplica debounce de 500 ms y reinicia a página 0', async () => {
    obtenerInscripciones
      .mockResolvedValueOnce(pagina([inscripcion], 0, 30, 3))
      .mockResolvedValueOnce(pagina([inscripcion], 2, 30, 3))
      .mockResolvedValueOnce(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(buscador(), { target: { value: 'Pérez' } });
    expect(obtenerInscripciones).toHaveBeenCalledTimes(2);

    await waitFor(
      () =>
        expect(obtenerInscripciones).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'Pérez' }),
        ),
      { timeout: 2000 },
    );
  });

  it('envía los filtros y reinicia a página 0', async () => {
    obtenerInscripciones
      .mockResolvedValueOnce(pagina([inscripcion], 2, 30, 3))
      .mockResolvedValue(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 2 }),
      ),
    );

    fireEvent.change(screen.getByLabelText('Filtrar por competencia'), {
      target: { value: 'C004' },
    });
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, idComp: 'C004' }),
      ),
    );

    fireEvent.change(screen.getByLabelText('Filtrar por estado de competencia'), {
      target: { value: 'En curso' },
    });
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, estadoComp: 'En curso' }),
      ),
    );

    fireEvent.change(screen.getByLabelText('Filtrar por finalización'), {
      target: { value: 'true' },
    });
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, completada: 'true' }),
      ),
    );
  });

  it('conserva búsqueda y filtros al paginar', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 20, 2));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.change(buscador(), { target: { value: 'Pérez' } });
    await waitFor(
      () =>
        expect(obtenerInscripciones).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'Pérez' }),
        ),
      { timeout: 2000 },
    );

    fireEvent.change(screen.getByLabelText('Filtrar por finalización'), {
      target: { value: 'true' },
    });
    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({ completada: 'true' }),
      ),
    );

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    await waitFor(() =>
      expect(obtenerInscripciones).toHaveBeenLastCalledWith(
        expect.objectContaining({
          page: 1,
          busqueda: 'Pérez',
          completada: 'true',
        }),
      ),
    );
  });
});

describe('ListadoInscripciones — alta de marcas', () => {
  it('ofrece añadir marca por fila y abre el modal con atleta y competencia fijos', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    const boton = screen.getByTitle('Añadir marca');
    expect(boton).not.toBeDisabled();
    fireEvent.click(boton);

    expect(
      screen.getByRole('heading', { name: 'Añadir marca' }),
    ).toBeInTheDocument();
    expect(
      screen.getByText('Juan Pérez Rodríguez (95051200123)'),
    ).toBeInTheDocument();
    expect(
      screen.getByText('Torneo Apertura (En curso)'),
    ).toBeInTheDocument();
  });

  it('deshabilita la acción si la competencia está Programada', async () => {
    obtenerInscripciones.mockResolvedValue(
      pagina([{ ...inscripcion, estadoComp: 'Programada' }], 0, 1, 1),
    );

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    expect(screen.getByTitle('Añadir marca')).toBeDisabled();
  });

  it('recarga el listado al guardar una marca desde el modal', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');
    const llamadas = obtenerInscripciones.mock.calls.length;

    fireEvent.click(screen.getByTitle('Añadir marca'));
    fireEvent.click(screen.getByRole('button', { name: 'Simular guardado marca' }));

    await waitFor(() =>
      expect(obtenerInscripciones.mock.calls.length).toBeGreaterThan(llamadas),
    );
  });
});

describe('ListadoInscripciones — mutaciones', () => {
  it('recarga al guardar desde el modal', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');
    const llamadas = obtenerInscripciones.mock.calls.length;

    fireEvent.click(screen.getByRole('button', { name: 'Nueva Inscripción' }));
    fireEvent.click(screen.getByRole('button', { name: 'Simular guardado' }));

    await waitFor(() =>
      expect(obtenerInscripciones.mock.calls.length).toBeGreaterThan(llamadas),
    );
  });

  it('advierte la cascada y elimina tras confirmar', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));
    obtenerInscripcion.mockResolvedValue({
      ...inscripcion,
      marcasAsociadas: 2,
    });

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        expect.objectContaining({
          title: '¿Eliminar inscripción?',
          text: expect.stringContaining(
            'Las 2 marcas asociadas se eliminarán en cascada.',
          ),
        }),
      ),
    );
    expect(eliminarInscripcion).toHaveBeenCalledWith('95051200123', 'C004');
  });

  it('informa y recarga cuando la inscripción ya no existe al abrir la confirmación', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));
    obtenerInscripcion.mockRejectedValue(
      Object.assign(new Error('No existe la inscripción.'), { status: 404 }),
    );

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');
    const llamadas = obtenerInscripciones.mock.calls.length;

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Información',
        'No existe la inscripción.',
        'info',
      ),
    );
    expect(eliminarInscripcion).not.toHaveBeenCalled();
    await waitFor(() =>
      expect(obtenerInscripciones.mock.calls.length).toBeGreaterThan(llamadas),
    );
  });

  it('muestra un mensaje genérico ante fallo de red al eliminar', async () => {
    obtenerInscripciones.mockResolvedValue(pagina([inscripcion], 0, 1, 1));
    eliminarInscripcion.mockRejectedValue(new TypeError('Failed to fetch'));

    renderConSesion(<ListadoInscripciones />);
    await screen.findByText('Juan Pérez Rodríguez');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error',
        'No se pudo completar la operación. Intente nuevamente.',
        'error',
      ),
    );
  });
});
