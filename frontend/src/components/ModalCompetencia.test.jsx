import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { obtenerTodasLasSedes } from '../api/sedeApi';
import { guardarCompetencia } from '../api/competenciaApi';
import ModalCompetencia from './ModalCompetencia';

vi.mock('../api/sedeApi', () => ({
  obtenerTodasLasSedes: vi.fn(),
}));

vi.mock('../api/competenciaApi', () => ({
  guardarCompetencia: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const estadio = {
  id: 'EST',
  nombre: 'Estadio El Campín',
  idCiudad: 'BOG',
  nombreCiudad: 'Bogotá',
  nombrePais: 'Colombia',
};

const coliseo = {
  id: 'COL',
  nombre: 'Coliseo El Pueblo',
  idCiudad: 'CALI',
  nombreCiudad: 'Cali',
  nombrePais: 'Colombia',
};

const competenciaProgramada = {
  id: 'C001',
  nombre: 'Maratón de Bogotá',
  estado: 'Programada',
  fechaInicio: '2026-08-15',
  fechaFin: '2026-08-16',
  idSede: 'EST',
  nombreSede: 'Estadio El Campín',
  idCiudad: 'BOG',
  nombreCiudad: 'Bogotá',
  inscripcionesAsociadas: 0,
};

const competenciaEnCurso = {
  ...competenciaProgramada,
  estado: 'En curso',
  fechaInicio: '2024-08-15',
  fechaFin: '2024-08-15',
  inscripcionesAsociadas: 3,
};

const MENSAJE_BLOQUEO =
  'Solo se pueden modificar la sede y las fechas mientras la competencia está "Programada".';

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const renderModal = (props = {}) =>
  render(
    <ModalCompetencia
      isOpen
      onClose={vi.fn()}
      competenciaEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const abrirModal = async (props = {}) => {
  const utils = renderModal(props);
  await screen.findByRole('option', {
    name: 'Estadio El Campín (Bogotá)',
  });
  return utils;
};

const llenar = (container, datos = {}) => {
  const valores = {
    nombre: 'Maratón de Bogotá',
    fechaInicio: '2026-08-15',
    fechaFin: '2026-08-16',
    idSede: 'EST',
    ...datos,
  };
  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

beforeEach(() => {
  vi.resetAllMocks();
  obtenerTodasLasSedes.mockResolvedValue([estadio, coliseo]);
  guardarCompetencia.mockResolvedValue({
    ...competenciaProgramada,
    id: 'C007',
  });
  Swal.fire.mockResolvedValue({});
});

describe('ModalCompetencia — estructura y catálogo de sedes', () => {
  it('muestra nombre, fechas, sede y el aviso de alta Programada', async () => {
    const { container } = await abrirModal();

    expect(
      screen.getByRole('heading', { name: 'Nueva Competencia' }),
    ).toBeInTheDocument();
    expect(screen.getByText('Nombre *')).toBeInTheDocument();
    expect(screen.getByText('Fecha de inicio *')).toBeInTheDocument();
    expect(screen.getByText('Fecha de fin previsto *')).toBeInTheDocument();
    expect(screen.getByText('Sede *')).toBeInTheDocument();
    expect(
      screen.getByText('La competencia se creará como Programada.'),
    ).toBeInTheDocument();
    expect(campo(container, 'idSede').tagName).toBe('SELECT');
    expect(campo(container, 'idSede').value).toBe('');
    expect(
      screen.getByRole('option', {
        name: 'Estadio El Campín (Bogotá)',
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Coliseo El Pueblo (Cali)' }),
    ).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('muestra la carga y deshabilita el desplegable de sedes', () => {
    obtenerTodasLasSedes.mockImplementation(() => new Promise(() => {}));
    const { container } = renderModal();

    expect(screen.getByText('Cargando sedes...')).toBeInTheDocument();
    expect(campo(container, 'idSede')).toBeDisabled();
    expect(botonGuardar()).toBeDisabled();
  });

  it('muestra el error de carga y permite reintentar', async () => {
    obtenerTodasLasSedes
      .mockRejectedValueOnce(new Error('fallo de red'))
      .mockResolvedValueOnce([estadio]);
    const { container } = renderModal();

    expect(
      await screen.findByText('No se pudieron cargar las sedes.'),
    ).toBeInTheDocument();
    expect(campo(container, 'idSede')).toBeDisabled();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('option', {
        name: 'Estadio El Campín (Bogotá)',
      }),
    ).toBeInTheDocument();
    expect(obtenerTodasLasSedes).toHaveBeenCalledTimes(2);
    expect(campo(container, 'idSede')).not.toBeDisabled();
  });

  it('muestra el estado vacío y bloquea el guardado', async () => {
    obtenerTodasLasSedes.mockResolvedValue([]);
    const { container } = renderModal();

    expect(
      await screen.findByText('No hay sedes disponibles.'),
    ).toBeInTheDocument();
    expect(campo(container, 'idSede')).toBeDisabled();
    expect(botonGuardar()).toBeDisabled();
  });
});

describe('ModalCompetencia — precarga y edición', () => {
  it('en edición Programada precarga los datos sin deshabilitar sede ni fechas', async () => {
    const { container } = await abrirModal({
      competenciaEditar: competenciaProgramada,
    });

    expect(
      screen.getByRole('heading', { name: 'Editar Competencia' }),
    ).toBeInTheDocument();
    expect(campo(container, 'nombre').value).toBe('Maratón de Bogotá');
    expect(campo(container, 'fechaInicio').value).toBe('2026-08-15');
    expect(campo(container, 'fechaFin').value).toBe('2026-08-16');
    expect(campo(container, 'idSede').value).toBe('EST');
    expect(campo(container, 'fechaInicio')).not.toBeDisabled();
    expect(campo(container, 'fechaFin')).not.toBeDisabled();
    expect(campo(container, 'idSede')).not.toBeDisabled();
    expect(
      screen.queryByText(MENSAJE_BLOQUEO),
    ).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('fuera de Programada deshabilita sede y fechas e informa el motivo', async () => {
    const { container } = await abrirModal({
      competenciaEditar: competenciaEnCurso,
    });

    expect(campo(container, 'nombre')).not.toBeDisabled();
    expect(campo(container, 'fechaInicio')).toBeDisabled();
    expect(campo(container, 'fechaFin')).toBeDisabled();
    expect(campo(container, 'idSede')).toBeDisabled();
    expect(screen.getByText(MENSAJE_BLOQUEO)).toBeInTheDocument();
  });

  it('fuera de Programada envía el ID y solo el nombre al guardar', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = await abrirModal({
      competenciaEditar: competenciaEnCurso,
      onClose,
      onGuardado,
    });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Maratón actualizado' },
    });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarCompetencia).toHaveBeenCalledWith(
        { id: 'C001', nombre: 'Maratón actualizado' },
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Competencia actualizada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});

describe('ModalCompetencia — validaciones inline', () => {
  it('muestra errores de nombre, fechas y sede tras interactuar', async () => {
    const { container } = await abrirModal();

    fireEvent.blur(campo(container, 'nombre'));
    fireEvent.blur(campo(container, 'fechaInicio'));
    fireEvent.blur(campo(container, 'fechaFin'));
    fireEvent.blur(campo(container, 'idSede'));

    expect(
      screen.getByText(
        'El nombre de la competencia debe tener entre 1 y 100 caracteres.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText('La fecha de inicio es obligatoria.'),
    ).toBeInTheDocument();
    expect(
      screen.getByText('La fecha de fin previsto es obligatoria.'),
    ).toBeInTheDocument();
    expect(screen.getByText('La sede es obligatoria.')).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('rechaza una fecha de fin anterior a la de inicio', async () => {
    const { container } = await abrirModal();

    fireEvent.change(campo(container, 'fechaInicio'), {
      target: { name: 'fechaInicio', value: '2026-08-16' },
    });
    fireEvent.change(campo(container, 'fechaFin'), {
      target: { name: 'fechaFin', value: '2026-08-15' },
    });
    fireEvent.blur(campo(container, 'fechaFin'));

    expect(
      screen.getByText(
        'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
      ),
    ).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });
});

describe('ModalCompetencia — guardado y errores', () => {
  it('normaliza, guarda y cierra al crear una competencia', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = await abrirModal({ onClose, onGuardado });

    llenar(container, {
      nombre: '  Maratón de Bogotá  ',
      idSede: 'EST',
    });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarCompetencia).toHaveBeenCalledWith(
        {
          nombre: 'Maratón de Bogotá',
          fechaInicio: '2026-08-15',
          fechaFin: '2026-08-16',
          idSede: 'EST',
        },
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Competencia creada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('en edición Programada envía el ID y todos los campos al guardar', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = await abrirModal({
      competenciaEditar: competenciaProgramada,
      onClose,
      onGuardado,
    });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Maratón de Bogotá 2026' },
    });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarCompetencia).toHaveBeenCalledWith(
        {
          id: 'C001',
          nombre: 'Maratón de Bogotá 2026',
          fechaInicio: '2026-08-15',
          fechaFin: '2026-08-16',
          idSede: 'EST',
        },
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Competencia actualizada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('muestra inline el 400 del servidor y mantiene abierto el modal', async () => {
    guardarCompetencia.mockRejectedValue(
      new Error(
        'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
      ),
    );
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(
      await screen.findByText(
        'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
      ),
    ).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('muestra el error genérico del servidor sin cerrar el modal', async () => {
    guardarCompetencia.mockRejectedValue(
      new Error('Ocurrió un error inesperado en el servidor.'),
    );
    const onClose = vi.fn();
    const { container } = await abrirModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'Ocurrió un error inesperado en el servidor.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
  });

  it('cancela y cierra sin guardar', async () => {
    const onClose = vi.fn();
    await abrirModal({ onClose });

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(guardarCompetencia).not.toHaveBeenCalled();
  });
});
