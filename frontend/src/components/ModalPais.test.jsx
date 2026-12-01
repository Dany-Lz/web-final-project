import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { consultarExistenciaPais, guardarPais } from '../api/paisApi';
import ModalPais from './ModalPais';

vi.mock('../api/paisApi', () => ({
  guardarPais: vi.fn(),
  consultarExistenciaPais: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const renderModal = (props = {}) =>
  render(
    <ModalPais
      isOpen
      onClose={vi.fn()}
      paisEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const llenar = (container, datos = {}) => {
  const valores = { id: 'CUB', nombre: 'Cuba', ...datos };
  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

beforeEach(() => {
  vi.resetAllMocks();
  guardarPais.mockResolvedValue({ id: 'CUB', nombre: 'Cuba' });
  consultarExistenciaPais.mockResolvedValue(false);
  Swal.fire.mockResolvedValue({});
});

describe('ModalPais — validación inline', () => {
  it('muestra el error del ID tras interactuar y deshabilita Guardar', () => {
    const { container } = renderModal();

    expect(botonGuardar()).toBeDisabled();
    expect(screen.queryByText('El ID del país es obligatorio.')).not.toBeInTheDocument();

    fireEvent.blur(campo(container, 'id'));

    expect(screen.getByText('El ID del país es obligatorio.')).toBeInTheDocument();
    expect(campo(container, 'id')).toHaveClass('input-with-error');
  });

  it('rechaza un ID que no tiene 3 letras', () => {
    const { container } = renderModal();

    llenar(container, { id: 'CU' });
    fireEvent.blur(campo(container, 'id'));

    expect(
      screen.getByText('El ID del país debe tener exactamente 3 letras (A-Z).'),
    ).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('habilita Guardar cuando los datos son válidos', async () => {
    const { container } = renderModal();

    llenar(container);

    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });
});

describe('ModalPais — pre-chequeo de ID', () => {
  it('muestra el error inline y deshabilita Guardar si el ID ya existe', async () => {
    consultarExistenciaPais.mockResolvedValue(true);
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'id'));

    expect(
      await screen.findByText('Ya existe un país con este ID.'),
    ).toBeInTheDocument();
    expect(consultarExistenciaPais).toHaveBeenCalledWith('CUB');
    expect(botonGuardar()).toBeDisabled();
  });

  it('no muestra error cuando el ID está libre', async () => {
    consultarExistenciaPais.mockResolvedValue(false);
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() => expect(consultarExistenciaPais).toHaveBeenCalledWith('CUB'));
    expect(
      screen.queryByText('Ya existe un país con este ID.'),
    ).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('normaliza el ID antes de consultar la existencia', async () => {
    consultarExistenciaPais.mockResolvedValue(false);
    const { container } = renderModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: ' cub ' },
    });
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() =>
      expect(consultarExistenciaPais).toHaveBeenCalledWith('CUB'),
    );
  });

  it('no bloquea el guardado si falla la consulta', async () => {
    consultarExistenciaPais.mockRejectedValue(new Error('fallo de red'));
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'id'));

    await waitFor(() => expect(consultarExistenciaPais).toHaveBeenCalled());
    expect(
      screen.queryByText('Ya existe un país con este ID.'),
    ).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('no consulta la existencia al editar', async () => {
    const { container } = renderModal({
      paisEditar: { id: 'CUB', nombre: 'Cuba' },
    });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'República de Cuba' },
    });
    fireEvent.blur(campo(container, 'id'));

    expect(consultarExistenciaPais).not.toHaveBeenCalled();
  });
});

describe('ModalPais — alta', () => {
  it('convierte el ID a mayúsculas mientras se escribe', () => {
    const { container } = renderModal();

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: 'cub' },
    });

    expect(campo(container, 'id').value).toBe('CUB');
  });

  it('aplica trim y mayúsculas, guarda, avisa y cierra', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = renderModal({ onClose, onGuardado });

    fireEvent.change(campo(container, 'id'), {
      target: { name: 'id', value: ' cub ' },
    });
    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: '  Cuba  ' },
    });

    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarPais).toHaveBeenCalledWith(
        { id: 'CUB', nombre: 'Cuba' },
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'País creado correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });
});

describe('ModalPais — edición', () => {
  const pais = { id: 'CUB', nombre: 'Cuba' };

  it('muestra el ID de solo lectura y lo envía sin cambios', async () => {
    const { container } = renderModal({ paisEditar: pais });

    expect(screen.getByRole('heading', { name: 'Editar País' })).toBeInTheDocument();
    const idInput = campo(container, 'id');
    expect(idInput).toBeDisabled();
    expect(idInput.value).toBe('CUB');

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'República de Cuba' },
    });
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarPais).toHaveBeenCalledWith(
        { id: 'CUB', nombre: 'República de Cuba' },
        true,
      ),
    );
  });

  it('no valida el formato del ID al editar', () => {
    renderModal({ paisEditar: { id: '12', nombre: 'Cuba' } });

    expect(botonGuardar()).not.toBeDisabled();
    expect(
      screen.queryByText('El ID del país debe tener exactamente 3 letras (A-Z).'),
    ).not.toBeInTheDocument();
  });
});

describe('ModalPais — error del servidor', () => {
  it('muestra el mensaje del servidor sin cerrar ni avisar éxito', async () => {
    const onClose = vi.fn();
    guardarPais.mockRejectedValue(new Error('Ya existe un país con ese nombre.'));
    const { container } = renderModal({ onClose });

    llenar(container);
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'Ya existe un país con ese nombre.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
    expect(Swal.fire).not.toHaveBeenCalledWith(
      '¡Éxito!',
      expect.any(String),
      'success',
    );
  });
});
