import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { obtenerCompetencia } from '../api/competenciaApi';
import { guardarMarca } from '../api/marcaApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import {
  MENSAJE_FECHA_ANTERIOR,
  MENSAJE_PUESTO_INVALIDO,
  MENSAJE_VALOR_INVALIDO,
} from '../utils/validacionesMarca';
import ModalMarca from './ModalMarca';

vi.mock('../api/tipoPruebaApi', () => ({
  obtenerTiposPrueba: vi.fn(),
}));

vi.mock('../api/competenciaApi', () => ({
  obtenerCompetencia: vi.fn(),
}));

vi.mock('../api/marcaApi', () => ({
  guardarMarca: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const velocidad = {
  idTipoPrueba: 1,
  nombre: '100m planos',
  unidadMedida: 'segundos',
};

const salto = {
  idTipoPrueba: 4,
  nombre: 'Salto alto',
  unidadMedida: 'metros',
};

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
};

const marcaEditar = {
  idMarca: 'M013',
  idAtleta: '95051200123',
  nombreAtleta: 'Juan',
  apellidosAtleta: 'Pérez Rodríguez',
  ciAtleta: '95051200123',
  idComp: 'C004',
  nombreComp: 'Torneo Apertura',
  estadoComp: 'En curso',
  idTipoPrueba: 1,
  nombreTipoPrueba: '100m planos',
  unidadMedida: 'segundos',
  valorMarca: 12.34,
  puesto: 2,
  fechaRegMarca: '2026-10-05',
};

const renderModal = (props = {}) =>
  render(
    <ModalMarca
      isOpen
      onClose={vi.fn()}
      inscripcion={inscripcion}
      marcaEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const seleccionarTipo = async (id = '1') => {
  const select = screen.getByLabelText('Tipo de prueba *');
  fireEvent.change(select, {
    target: { name: 'idTipoPrueba', value: id },
  });
};

const escribir = (label, name, value) => {
  const campo = screen.getByLabelText(label);
  fireEvent.change(campo, { target: { name, value } });
  fireEvent.blur(campo);
  return campo;
};

const completarAlta = async () => {
  await screen.findByRole('option', { name: '100m planos (segundos)' });
  await seleccionarTipo('1');
  escribir('Valor *', 'valorMarca', '12,5');
  escribir('Puesto *', 'puesto', '2');
  escribir('Fecha de registro', 'fechaRegMarca', '2026-10-05');
};

beforeEach(() => {
  vi.resetAllMocks();
  obtenerTiposPrueba.mockResolvedValue([velocidad, salto]);
  obtenerCompetencia.mockResolvedValue(competencia);
  guardarMarca.mockResolvedValue({});
  Swal.fire.mockResolvedValue({});
});

describe('ModalMarca — alta, datos fijos y tipos de prueba', () => {
  it('muestra atleta y competencia de solo lectura y carga los tipos', async () => {
    renderModal();

    expect(
      screen.getByRole('heading', { name: 'Nueva Marca' }),
    ).toBeInTheDocument();
    expect(
      screen.getByDisplayValue('Juan Pérez Rodríguez (95051200123)'),
    ).toBeDisabled();
    expect(
      await screen.findByDisplayValue('Torneo Apertura (En curso)'),
    ).toBeDisabled();
    expect(screen.getByLabelText('Tipo de prueba *')).toBeInTheDocument();
    expect(screen.getByLabelText('Valor *')).toBeInTheDocument();
    expect(screen.getByLabelText('Puesto *')).toBeInTheDocument();
    expect(screen.getByLabelText('Fecha de registro')).toBeInTheDocument();

    expect(obtenerTiposPrueba).toHaveBeenCalledTimes(1);
    expect(
      await screen.findByRole('option', { name: '100m planos (segundos)' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('option', { name: 'Salto alto (metros)' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('muestra la carga de tipos y bloquea el guardado', async () => {
    let resolver;
    obtenerTiposPrueba.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderModal();

    expect(
      screen.getByText('Cargando tipos de prueba...'),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();

    await act(async () => {
      resolver([velocidad]);
    });

    expect(
      await screen.findByRole('option', { name: '100m planos (segundos)' }),
    ).toBeInTheDocument();
  });

  it('muestra error al cargar tipos y permite reintentar', async () => {
    obtenerTiposPrueba
      .mockRejectedValueOnce(new Error('fallo de red'))
      .mockResolvedValueOnce([velocidad]);

    renderModal();

    expect(
      await screen.findByText('No se pudieron cargar los tipos de prueba.'),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('option', { name: '100m planos (segundos)' }),
    ).toBeInTheDocument();
  });

  it('muestra el vacío de tipos y bloquea el guardado', async () => {
    obtenerTiposPrueba.mockResolvedValue([]);

    renderModal();

    expect(
      await screen.findByText('No hay tipos de prueba disponibles.'),
    ).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('limita la fecha de registro al rango de la competencia', async () => {
    renderModal();

    await screen.findByDisplayValue('Torneo Apertura (En curso)');

    expect(obtenerCompetencia).toHaveBeenCalledWith('C004');
    expect(screen.getByLabelText('Fecha de registro')).toHaveAttribute(
      'min',
      '2026-10-01',
    );
    expect(screen.getByLabelText('Fecha de registro')).toHaveAttribute(
      'max',
      '2026-10-10',
    );
  });
});

describe('ModalMarca — validación, envío y edición', () => {
  it('valida inline valor, puesto y fecha y bloquea el guardado', async () => {
    renderModal();
    await screen.findByDisplayValue('Torneo Apertura (En curso)');

    escribir('Valor *', 'valorMarca', '0');
    expect(screen.getByText(MENSAJE_VALOR_INVALIDO)).toBeInTheDocument();

    escribir('Puesto *', 'puesto', '0');
    expect(screen.getByText(MENSAJE_PUESTO_INVALIDO)).toBeInTheDocument();

    escribir('Puesto *', 'puesto', '1000');
    expect(screen.getByText(MENSAJE_PUESTO_INVALIDO)).toBeInTheDocument();

    escribir('Fecha de registro', 'fechaRegMarca', '2026-09-30');
    expect(screen.getByText(MENSAJE_FECHA_ANTERIOR)).toBeInTheDocument();

    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });

  it('guarda el alta con los valores normalizados y cierra al tener éxito', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    renderModal({ onClose, onGuardado });

    await completarAlta();
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarMarca).toHaveBeenCalledWith(
        expect.objectContaining({
          idMarca: null,
          idAtleta: '95051200123',
          idComp: 'C004',
          idTipoPrueba: 1,
          valorMarca: 12.5,
          puesto: 2,
          fechaRegMarca: '2026-10-05',
        }),
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Marca creada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalled();
    expect(onClose).toHaveBeenCalled();
  });

  it('asocia el 400 del servidor al campo y no cierra', async () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    await completarAlta();
    guardarMarca.mockRejectedValue(
      Object.assign(new Error(MENSAJE_PUESTO_INVALIDO), { status: 400 }),
    );

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText(MENSAJE_PUESTO_INVALIDO)).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('mantiene abierto el modal ante un fallo genérico', async () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    await completarAlta();
    guardarMarca.mockRejectedValue(new Error('No se pudo conectar con el servidor.'));

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'No se pudo conectar con el servidor.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
  });

  it('cancela sin guardar', () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(onClose).toHaveBeenCalled();
    expect(guardarMarca).not.toHaveBeenCalled();
  });

  it('precarga la edición y deja fijos atleta, competencia y tipo', async () => {
    renderModal({ inscripcion: null, marcaEditar });

    expect(
      screen.getByRole('heading', { name: 'Editar Marca' }),
    ).toBeInTheDocument();
    expect(
      screen.getByDisplayValue('Juan Pérez Rodríguez (95051200123)'),
    ).toBeDisabled();
    expect(
      await screen.findByDisplayValue('Torneo Apertura (En curso)'),
    ).toBeDisabled();
    expect(
      screen.getByDisplayValue('100m planos (segundos)'),
    ).toBeDisabled();
    expect(screen.getByLabelText('Valor *')).toHaveValue('12,34');
    expect(screen.getByLabelText('Puesto *')).toHaveValue(2);
    expect(screen.getByLabelText('Fecha de registro')).toHaveValue(
      '2026-10-05',
    );
    expect(obtenerTiposPrueba).not.toHaveBeenCalled();

    await waitFor(() =>
      expect(screen.getByLabelText('Fecha de registro')).toHaveAttribute(
        'min',
        '2026-10-01',
      ),
    );
  });

  it('guarda la edición y muestra el mensaje de actualización', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    renderModal({
      inscripcion: null,
      marcaEditar,
      onClose,
      onGuardado,
    });

    await screen.findByDisplayValue('Torneo Apertura (En curso)');

    escribir('Valor *', 'valorMarca', '13,45');
    escribir('Puesto *', 'puesto', '3');
    escribir('Fecha de registro', 'fechaRegMarca', '2026-10-06');

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarMarca).toHaveBeenCalledWith(
        expect.objectContaining({
          idMarca: 'M013',
          valorMarca: 13.45,
          puesto: 3,
          fechaRegMarca: '2026-10-06',
        }),
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Marca actualizada correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalled();
    expect(onClose).toHaveBeenCalled();
  });

  it('conserva una fecha heredada fuera del rango si no se modifica', async () => {
    obtenerCompetencia.mockResolvedValue({
      ...competencia,
      fechaInicio: '2026-11-01',
      fechaFin: '2026-11-10',
    });
    renderModal({ inscripcion: null, marcaEditar });

    await screen.findByDisplayValue('Torneo Apertura (En curso)');

    expect(
      screen.queryByText(MENSAJE_FECHA_ANTERIOR),
    ).not.toBeInTheDocument();

    escribir('Puesto *', 'puesto', '4');
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(guardarMarca).toHaveBeenCalledWith(
        expect.objectContaining({
          idMarca: 'M013',
          fechaRegMarca: '2026-10-05',
          puesto: 4,
        }),
        true,
      ),
    );
  });

  it('exige valor y puesto al editar una marca heredada nula', async () => {
    renderModal({
      inscripcion: null,
      marcaEditar: {
        ...marcaEditar,
        valorMarca: null,
        puesto: null,
        fechaRegMarca: null,
      },
    });

    await screen.findByDisplayValue('Torneo Apertura (En curso)');

    expect(screen.getByLabelText('Valor *')).toHaveValue('');
    expect(screen.getByLabelText('Puesto *')).toHaveValue(null);
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeDisabled();
  });
});
