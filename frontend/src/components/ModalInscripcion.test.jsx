import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { obtenerAtletas } from '../api/atletaApi';
import {
  obtenerCompetencia,
  obtenerCompetencias,
} from '../api/competenciaApi';
import { obtenerTodosLosEntrenadores } from '../api/entrenadorApi';
import { guardarInscripcion } from '../api/inscripcionApi';
import ModalInscripcion from './ModalInscripcion';

vi.mock('../api/atletaApi', () => ({
  obtenerAtletas: vi.fn(),
}));

vi.mock('../api/competenciaApi', () => ({
  obtenerCompetencia: vi.fn(),
  obtenerCompetencias: vi.fn(),
}));

vi.mock('../api/entrenadorApi', () => ({
  obtenerTodosLosEntrenadores: vi.fn(),
}));

vi.mock('../api/inscripcionApi', () => ({
  guardarInscripcion: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const juan = {
  numId: '95051200123',
  nombre: 'Juan',
  apellidos: 'Pérez Rodríguez',
  categoria: 'Profesional',
};

const ana = {
  numId: '96051200456',
  nombre: 'Ana',
  apellidos: 'Martínez',
  categoria: 'Amateur',
};

const programada = {
  id: 'C003',
  nombre: 'Copa de la Amistad',
  estado: 'Programada',
  fechaInicio: '2026-10-05',
  fechaFin: '2026-10-10',
};

const enCurso = {
  id: 'C004',
  nombre: 'Torneo Apertura',
  estado: 'En curso',
  fechaInicio: '2026-10-05',
  fechaFin: '2026-10-10',
};

const entrenador = {
  ci: '75031000001',
  nombre: 'Pedro',
  apellidos: 'Entrenador',
  direccion: 'Calle 1',
};

const inscripcionEdicion = {
  idAtleta: '95051200123',
  nombreAtleta: 'Juan Pérez Rodríguez',
  idComp: 'C004',
  nombreComp: 'Torneo Apertura',
  estadoComp: 'En curso',
  fechaInicioInsc: '2026-10-05',
  fechaFinReal: '2026-10-06',
  resultado: 'Finalista',
  cantMedallas: 1,
  ciEntrenador: '75031000001',
  nombreEntrenador: 'Pedro Entrenador',
};

const inscripcionProgramada = {
  ...inscripcionEdicion,
  idComp: 'C003',
  nombreComp: 'Copa de la Amistad',
  estadoComp: 'Programada',
  fechaFinReal: null,
  resultado: 'Participante',
  cantMedallas: 2,
};

const renderModal = (props = {}) =>
  render(
    <ModalInscripcion
      isOpen
      onClose={vi.fn()}
      inscripcionEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const seleccionar = (label, value) => {
  fireEvent.change(screen.getByLabelText(label), {
    target: { value },
  });
};

const buscarAtleta = async () => {
  const input = screen.getByRole('combobox', { name: 'Buscar atleta' });
  fireEvent.focus(input);
  return input;
};

const buscarCompetencia = async () => {
  const input = screen.getByRole('combobox', {
    name: 'Buscar competencia',
  });
  fireEvent.focus(input);
  return input;
};

const seleccionarAtleta = async (nombre = /Juan Pérez Rodríguez/) => {
  await buscarAtleta();
  fireEvent.click(await screen.findByRole('option', { name: nombre }));
};

const seleccionarCompetencia = async (
  nombre = /Copa de la Amistad/,
) => {
  await buscarCompetencia();
  fireEvent.click(await screen.findByRole('option', { name: nombre }));
};

beforeEach(() => {
  vi.resetAllMocks();
  obtenerAtletas.mockResolvedValue({
    content: [juan, ana],
    page: 0,
    size: 8,
    totalElements: 2,
    totalPages: 1,
  });
  obtenerCompetencias.mockResolvedValue({
    content: [programada],
    page: 0,
    size: 8,
    totalElements: 1,
    totalPages: 1,
  });
  obtenerCompetencia.mockImplementation((id) =>
    Promise.resolve(id === 'C003' ? programada : enCurso),
  );
  obtenerTodosLosEntrenadores.mockResolvedValue([entrenador]);
  guardarInscripcion.mockResolvedValue({});
  Swal.fire.mockResolvedValue({});
});

describe('ModalInscripcion — estructura y selectores', () => {
  it('muestra los campos, los valores informativos y carga paginada', async () => {
    renderModal();

    expect(
      screen.getByRole('heading', { name: 'Nueva Inscripción' }),
    ).toBeInTheDocument();
    expect(screen.getByLabelText('Atleta *')).toBeInTheDocument();
    expect(screen.getByLabelText('Competencia *')).toBeInTheDocument();
    expect(screen.getByLabelText('Fecha de inicio *')).toBeInTheDocument();
    expect(screen.getByLabelText('Fecha de fin real')).toBeInTheDocument();
    expect(screen.getByLabelText('Resultado *')).toBeDisabled();
    expect(screen.getByLabelText('Resultado *')).toHaveValue('Participante');
    expect(screen.getByLabelText('Medallas *')).toBeDisabled();
    expect(screen.getByLabelText('Medallas *')).toHaveValue(0);
    expect(screen.getByLabelText('Entrenador')).toBeInTheDocument();
    expect(
      screen.getByRole('combobox', { name: 'Buscar atleta' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('combobox', { name: 'Buscar competencia' }),
    ).toBeInTheDocument();

    await waitFor(() =>
      expect(obtenerAtletas).toHaveBeenCalledWith(
        expect.objectContaining({ busqueda: '', page: 0, size: 8 }),
      ),
    );
    expect(obtenerCompetencias).toHaveBeenCalledWith(
      expect.objectContaining({
        busqueda: '',
        estado: 'Programada',
        page: 0,
        size: 8,
      }),
    );
    expect(obtenerAtletas).not.toHaveBeenCalledWith(
      expect.objectContaining({ size: 100 }),
    );

    await buscarAtleta();
    expect(
      await screen.findByRole('option', { name: /Juan Pérez Rodríguez/ }),
    ).toBeInTheDocument();
    await buscarCompetencia();
    expect(
      await screen.findByRole('option', { name: /Copa de la Amistad/ }),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole('option', { name: 'Sin entrenador' }),
    ).toBeInTheDocument();
    expect(
      await screen.findByRole('option', { name: /Pedro Entrenador/ }),
    ).toBeInTheDocument();
  });

  it('consulta atletas al servidor tras el debounce', async () => {
    renderModal();

    const input = await buscarAtleta();
    await screen.findByRole('option', { name: /Juan Pérez Rodríguez/ });

    fireEvent.change(input, { target: { value: 'ana' } });

    await waitFor(
      () =>
        expect(obtenerAtletas).toHaveBeenLastCalledWith(
          expect.objectContaining({ busqueda: 'ana', page: 0, size: 8 }),
        ),
      { timeout: 2000 },
    );
  });

  it('precarga la fecha y bloquea fin y resultado en Programada', async () => {
    renderModal();

    await seleccionarCompetencia();

    const fechaInicio = screen.getByLabelText('Fecha de inicio *');
    const fechaFin = screen.getByLabelText('Fecha de fin real');
    const resultado = screen.getByLabelText('Resultado *');

    expect(fechaInicio).toHaveValue('2026-10-05');
    expect(fechaInicio).toHaveAttribute('min', '2026-10-05');
    expect(fechaInicio).toHaveAttribute('max', '2026-10-10');
    expect(fechaFin).toBeDisabled();
    expect(resultado).toBeDisabled();
    expect(resultado).toHaveValue('Participante');
    expect(
      screen.queryByRole('option', { name: 'Ganador' }),
    ).not.toBeInTheDocument();
  });

  it('muestra los estados de catálogo vacío', async () => {
    obtenerAtletas.mockResolvedValue({ content: [] });
    obtenerCompetencias.mockResolvedValue({ content: [] });
    obtenerTodosLosEntrenadores.mockResolvedValue([]);

    renderModal();
    await buscarAtleta();
    await buscarCompetencia();

    expect(
      await screen.findByText('No hay atletas disponibles.'),
    ).toBeInTheDocument();
    expect(
      await screen.findByText('No hay competencias programadas.'),
    ).toBeInTheDocument();
    expect(
      await screen.findByText('No hay entrenadores disponibles.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('muestra error de carga y permite reintentar competencias', async () => {
    obtenerCompetencias
      .mockRejectedValueOnce(new Error('fallo de red'))
      .mockResolvedValueOnce({
        content: [programada],
        page: 0,
        size: 8,
        totalElements: 1,
        totalPages: 1,
      });

    renderModal();
    await buscarCompetencia();

    expect(
      await screen.findByText('No se pudieron cargar las competencias.'),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('option', { name: /Copa de la Amistad/ }),
    ).toBeInTheDocument();
  });
});

describe('ModalInscripcion — alta', () => {
  it('guarda con los valores por defecto y cierra al tener éxito', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    renderModal({ onClose, onGuardado });

    await seleccionarAtleta();
    await seleccionarCompetencia();
    seleccionar('Entrenador', '75031000001');

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarInscripcion).toHaveBeenCalledWith(
        {
          idAtleta: '95051200123',
          idComp: 'C003',
          fechaInicioInsc: '2026-10-05',
          fechaFinReal: null,
          resultado: 'Participante',
          cantMedallas: 0,
          ciEntrenador: '75031000001',
        },
        false,
      ),
    );
    expect(onGuardado).toHaveBeenCalled();
    expect(onClose).toHaveBeenCalled();
  });

  it('asocia el 400 del servidor al campo correspondiente y no cierra', async () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    await seleccionarAtleta();
    await seleccionarCompetencia();
    guardarInscripcion.mockRejectedValue(
      new Error('La cantidad de medallas debe ser un entero mayor o igual que 0.'),
    );

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(
      await screen.findByText(
        'La cantidad de medallas debe ser un entero mayor o igual que 0.',
      ),
    ).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('cancela sin guardar', async () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(onClose).toHaveBeenCalled();
    expect(guardarInscripcion).not.toHaveBeenCalled();
  });
});

describe('ModalInscripcion — edición', () => {
  it('en curso permite editar resultado y medallas y guarda los cambios', async () => {
    const onGuardado = vi.fn();
    renderModal({
      inscripcionEditar: inscripcionEdicion,
      onGuardado,
    });

    expect(
      screen.getByRole('heading', { name: 'Editar Inscripción' }),
    ).toBeInTheDocument();
    expect(
      screen.getByDisplayValue('Juan Pérez Rodríguez (95051200123)'),
    ).toBeDisabled();
    expect(
      await screen.findByDisplayValue('Torneo Apertura (En curso)'),
    ).toBeDisabled();
    expect(screen.getByLabelText('Fecha de fin real')).not.toBeDisabled();
    expect(screen.getByLabelText('Resultado *')).not.toBeDisabled();
    expect(screen.getByLabelText('Medallas *')).not.toBeDisabled();

    seleccionar('Resultado *', 'Ganador');
    fireEvent.change(screen.getByLabelText('Medallas *'), {
      target: { name: 'cantMedallas', value: '3' },
    });
    fireEvent.blur(screen.getByLabelText('Medallas *'));

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarInscripcion).toHaveBeenCalledWith(
        {
          idAtleta: '95051200123',
          idComp: 'C004',
          fechaInicioInsc: '2026-10-05',
          fechaFinReal: '2026-10-06',
          resultado: 'Ganador',
          cantMedallas: 3,
          ciEntrenador: '75031000001',
        },
        true,
      ),
    );
    expect(onGuardado).toHaveBeenCalled();
    expect(obtenerAtletas).not.toHaveBeenCalled();
    expect(obtenerCompetencias).not.toHaveBeenCalled();
  });

  it('valida inline las medallas en una edición editable', async () => {
    renderModal({ inscripcionEditar: inscripcionEdicion });

    await screen.findByDisplayValue('Torneo Apertura (En curso)');
    const medallas = screen.getByLabelText('Medallas *');
    fireEvent.change(medallas, {
      target: { name: 'cantMedallas', value: '-1' },
    });
    fireEvent.blur(medallas);

    expect(
      screen.getByText(
        'La cantidad de medallas debe ser un entero mayor o igual que 0.',
      ),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('con competencia Programada deja resultado y medallas de solo lectura', async () => {
    renderModal({ inscripcionEditar: inscripcionProgramada });

    await screen.findByDisplayValue('Copa de la Amistad (Programada)');

    expect(screen.getByLabelText('Fecha de fin real')).toBeDisabled();
    expect(screen.getByLabelText('Resultado *')).toBeDisabled();
    expect(screen.getByLabelText('Resultado *')).toHaveValue('Participante');
    expect(screen.getByLabelText('Medallas *')).toBeDisabled();
    expect(screen.getByLabelText('Medallas *')).toHaveValue(2);

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarInscripcion).toHaveBeenCalledWith(
        {
          idAtleta: '95051200123',
          idComp: 'C003',
          fechaInicioInsc: '2026-10-05',
          fechaFinReal: null,
          resultado: 'Participante',
          cantMedallas: 2,
          ciEntrenador: '75031000001',
        },
        true,
      ),
    );
  });

  it('muestra error si no se puede cargar la competencia en edición', async () => {
    obtenerCompetencia.mockRejectedValue(new Error('fallo'));

    renderModal({ inscripcionEditar: inscripcionEdicion });

    expect(
      await screen.findByText('No se pudieron cargar las competencias.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });
});
