import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  consultarExistenciaEntrenador,
  guardarEntrenador,
} from '../api/entrenadorApi';
import ModalEntrenador from './ModalEntrenador';

vi.mock('../api/entrenadorApi', () => ({
  guardarEntrenador: vi.fn(),
  consultarExistenciaEntrenador: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const CI_EXISTENTE = 'Ya existe un entrenador con este CI.';

const entrenador = {
  ci: '75031000001',
  nombre: 'Ana',
  apellidos: 'Pérez',
  direccion: 'Calle 1',
  inscripcionesAsociadas: 2,
};

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const renderModal = (props = {}) =>
  render(
    <ModalEntrenador
      isOpen
      onClose={vi.fn()}
      entrenadorEditar={null}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

const llenar = (container, datos = {}) => {
  const valores = {
    ci: '75031000001',
    nombre: 'Ana',
    apellidos: 'Pérez',
    direccion: 'Calle 1',
    ...datos,
  };
  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

beforeEach(() => {
  vi.resetAllMocks();
  consultarExistenciaEntrenador.mockResolvedValue(false);
  guardarEntrenador.mockResolvedValue(entrenador);
  Swal.fire.mockResolvedValue({});
});

describe('ModalEntrenador — estructura y precarga', () => {
  it('muestra CI, Nombre, Apellidos y Dirección vacíos en alta', () => {
    const { container } = renderModal();

    expect(
      screen.getByRole('heading', { name: 'Nuevo Entrenador' }),
    ).toBeInTheDocument();
    expect(screen.getByText('CI *')).toBeInTheDocument();
    expect(screen.getByText('Nombre *')).toBeInTheDocument();
    expect(screen.getByText('Apellidos *')).toBeInTheDocument();
    expect(screen.getByText('Dirección')).toBeInTheDocument();
    expect(campo(container, 'ci')).toBeEnabled();
    expect(campo(container, 'ci').value).toBe('');
    expect(campo(container, 'nombre').value).toBe('');
    expect(campo(container, 'apellidos').value).toBe('');
    expect(campo(container, 'direccion').value).toBe('');
    expect(botonGuardar()).toBeDisabled();
  });

  it('en edición precarga los valores y deshabilita el CI', () => {
    const { container } = renderModal({ entrenadorEditar: entrenador });

    expect(
      screen.getByRole('heading', { name: 'Editar Entrenador' }),
    ).toBeInTheDocument();
    expect(campo(container, 'ci')).toBeDisabled();
    expect(campo(container, 'ci').value).toBe('75031000001');
    expect(campo(container, 'nombre').value).toBe('Ana');
    expect(campo(container, 'apellidos').value).toBe('Pérez');
    expect(campo(container, 'direccion').value).toBe('Calle 1');
  });

  it('no renderiza nada cuando está cerrado', () => {
    renderModal({ isOpen: false });

    expect(
      screen.queryByRole('heading', { name: 'Nuevo Entrenador' }),
    ).not.toBeInTheDocument();
  });
});

describe('ModalEntrenador — validaciones inline', () => {
  it('muestra el error del CI tras interactuar y bloquea Guardar', () => {
    const { container } = renderModal();

    fireEvent.change(campo(container, 'ci'), {
      target: { name: 'ci', value: '123' },
    });
    fireEvent.blur(campo(container, 'ci'));

    expect(
      screen.getByText('El CI del entrenador debe tener 11 dígitos.'),
    ).toBeInTheDocument();
    expect(campo(container, 'ci')).toHaveClass('input-with-error');
    expect(consultarExistenciaEntrenador).not.toHaveBeenCalled();
    expect(botonGuardar()).toBeDisabled();
  });

  it('muestra errores de nombre, apellidos y dirección', () => {
    const { container } = renderModal();

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'A' },
    });
    fireEvent.blur(campo(container, 'nombre'));
    fireEvent.change(campo(container, 'apellidos'), {
      target: { name: 'apellidos', value: 'Pérez-Gómez' },
    });
    fireEvent.blur(campo(container, 'apellidos'));
    fireEvent.change(campo(container, 'direccion'), {
      target: { name: 'direccion', value: 'A'.repeat(201) },
    });
    fireEvent.blur(campo(container, 'direccion'));

    expect(
      screen.getByText(
        'El nombre del entrenador debe tener entre 2 y 50 caracteres.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText(
        'Los apellidos del entrenador solo pueden contener letras y espacios.',
      ),
    ).toBeInTheDocument();
    expect(
      screen.getByText('La dirección no puede superar los 200 caracteres.'),
    ).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();
  });

  it('permite guardar con dirección vacía', async () => {
    const { container } = renderModal();

    llenar(container, { direccion: '' });

    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('no envía si hay errores y avisa al usuario', () => {
    const { container } = renderModal();

    fireEvent.submit(container.querySelector('form'));

    expect(Swal.fire).toHaveBeenCalledWith(
      'Atención',
      'Por favor, corrija los errores en rojo antes de guardar.',
      'warning',
    );
    expect(guardarEntrenador).not.toHaveBeenCalled();
  });
});

describe('ModalEntrenador — pre-chequeo de CI', () => {
  it('consulta al salir con un CI válido y libre, mostrando el estado pendiente', async () => {
    let resolver;
    consultarExistenciaEntrenador.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'ci'));

    expect(
      screen.getByText('Verificando CI...'),
    ).toBeInTheDocument();
    expect(consultarExistenciaEntrenador).toHaveBeenCalledWith('75031000001');
    expect(botonGuardar()).toBeDisabled();

    await act(async () => {
      resolver(false);
    });

    expect(screen.queryByText('Verificando CI...')).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('marca el CI existente inline y bloquea Guardar', async () => {
    consultarExistenciaEntrenador.mockResolvedValue(true);
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'ci'));

    expect(await screen.findByText(CI_EXISTENTE)).toBeInTheDocument();
    expect(campo(container, 'ci')).toHaveClass('input-with-error');
    expect(botonGuardar()).toBeDisabled();
  });

  it('limpia el error cuando el CI está libre', async () => {
    consultarExistenciaEntrenador
      .mockResolvedValueOnce(true)
      .mockResolvedValueOnce(false);
    const { container } = renderModal();

    llenar(container, { ci: '75031000002' });
    fireEvent.blur(campo(container, 'ci'));
    expect(await screen.findByText(CI_EXISTENTE)).toBeInTheDocument();

    fireEvent.change(campo(container, 'ci'), {
      target: { name: 'ci', value: '75031000001' },
    });
    fireEvent.blur(campo(container, 'ci'));

    await waitFor(() =>
      expect(consultarExistenciaEntrenador).toHaveBeenLastCalledWith(
        '75031000001',
      ),
    );
    await waitFor(() =>
      expect(screen.queryByText(CI_EXISTENTE)).not.toBeInTheDocument(),
    );
  });

  it('un fallo de red no bloquea el guardado', async () => {
    consultarExistenciaEntrenador.mockRejectedValue(
      new TypeError('Failed to fetch'),
    );
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'ci'));

    await waitFor(() =>
      expect(consultarExistenciaEntrenador).toHaveBeenCalled(),
    );
    expect(screen.queryByText(CI_EXISTENTE)).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('ignora una respuesta obsoleta del pre-chequeo', async () => {
    let resolverVieja;
    let resolverNueva;
    consultarExistenciaEntrenador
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
    const { container } = renderModal();

    llenar(container, { ci: '75031000002' });
    fireEvent.blur(campo(container, 'ci'));
    await waitFor(() => expect(resolverVieja).toBeTypeOf('function'));

    fireEvent.change(campo(container, 'ci'), {
      target: { name: 'ci', value: '75031000001' },
    });
    fireEvent.blur(campo(container, 'ci'));
    await waitFor(() => expect(resolverNueva).toBeTypeOf('function'));

    await act(async () => {
      resolverNueva(false);
    });
    await act(async () => {
      resolverVieja(true);
    });

    expect(screen.queryByText(CI_EXISTENTE)).not.toBeInTheDocument();
  });

  it('en edición no consulta el CI', () => {
    const { container } = renderModal({ entrenadorEditar: entrenador });

    fireEvent.blur(campo(container, 'ci'));

    expect(consultarExistenciaEntrenador).not.toHaveBeenCalled();
  });
});

describe('ModalEntrenador — guardado y errores', () => {
  it('normaliza y crea, avisa, recarga y cierra', async () => {
    const onClose = vi.fn();
    const onGuardado = vi.fn();
    const { container } = renderModal({ onClose, onGuardado });

    llenar(container, {
      ci: ' 75031000002 ',
      nombre: '  Ana   María ',
      apellidos: '  Pérez   Gómez  ',
      direccion: '  Calle 1  ',
    });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarEntrenador).toHaveBeenCalledWith(
        {
          ci: '75031000002',
          nombre: 'Ana María',
          apellidos: 'Pérez Gómez',
          direccion: 'Calle 1',
        },
        false,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Entrenador creado correctamente.',
      'success',
    );
    expect(onGuardado).toHaveBeenCalledTimes(1);
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('convierte una dirección vacía en nula al guardar', async () => {
    const { container } = renderModal();

    llenar(container, { direccion: '   ' });
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarEntrenador).toHaveBeenCalledWith(
        expect.objectContaining({ direccion: null }),
        false,
      ),
    );
  });

  it('en edición envía PUT con el CI y muestra el mensaje de actualizado', async () => {
    const { container } = renderModal({ entrenadorEditar: entrenador });

    fireEvent.change(campo(container, 'nombre'), {
      target: { name: 'nombre', value: 'Ana Nueva' },
    });
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(guardarEntrenador).toHaveBeenCalledWith(
        {
          ci: '75031000001',
          nombre: 'Ana Nueva',
          apellidos: 'Pérez',
          direccion: 'Calle 1',
        },
        true,
      ),
    );
    expect(Swal.fire).toHaveBeenCalledWith(
      '¡Éxito!',
      'Entrenador actualizado correctamente.',
      'success',
    );
  });

  it('muestra inline el duplicado devuelto por el servidor sin cerrar', async () => {
    guardarEntrenador.mockRejectedValue(
      new Error('Ya existe un entrenador con el CI 75031000001.'),
    );
    const onClose = vi.fn();
    const { container } = renderModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(await screen.findByText(CI_EXISTENTE)).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('asocia al campo un 400 de validación del servidor', async () => {
    guardarEntrenador.mockRejectedValue(
      new Error(
        'El nombre del entrenador solo puede contener letras y espacios.',
      ),
    );
    const onClose = vi.fn();
    const { container } = renderModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    expect(
      await screen.findByText(
        'El nombre del entrenador solo puede contener letras y espacios.',
      ),
    ).toBeInTheDocument();
    expect(onClose).not.toHaveBeenCalled();
  });

  it('mantiene abierto y muestra el mensaje ante fallo de red o servidor', async () => {
    guardarEntrenador.mockRejectedValue(
      new Error('No se pudo conectar con el servidor.'),
    );
    const onClose = vi.fn();
    const { container } = renderModal({ onClose });

    llenar(container);
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'No se pudo conectar con el servidor.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
  });

  it('cancela y cierra sin guardar', () => {
    const onClose = vi.fn();
    renderModal({ onClose });

    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(onClose).toHaveBeenCalledTimes(1);
    expect(guardarEntrenador).not.toHaveBeenCalled();
  });
});
