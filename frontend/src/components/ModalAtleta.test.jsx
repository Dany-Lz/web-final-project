import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { consultarExistenciaAtleta, guardarAtleta } from '../api/atletaApi';
import ModalAtleta from './ModalAtleta';

vi.mock('../api/atletaApi', () => ({
  guardarAtleta: vi.fn(),
  consultarExistenciaAtleta: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const paises = [
  { id: 'CU', nombre: 'Cuba' },
  { id: 'MX', nombre: 'México' },
];

const atletaValido = {
  numId: '98010112345',
  nombre: 'Ana',
  apellidos: 'Pérez',
  fechaNacimiento: '1998-01-01',
  sexo: 'F',
  contacto: '555-1234',
  categoria: 'Amateur',
  pais: { id: 'CU', nombre: 'Cuba' },
};

const campo = (container, name) => container.querySelector(`[name="${name}"]`);
const botonGuardar = () => screen.getByRole('button', { name: 'Guardar' });

const llenar = (container, datos = {}) => {
  const valores = {
    numId: '98010112345',
    nombre: 'Ana',
    apellidos: 'Pérez',
    fechaNacimiento: '1998-01-01',
    sexo: 'F',
    contacto: '555-1234',
    categoria: 'Amateur',
    idPais: 'CU',
    ...datos,
  };

  Object.entries(valores).forEach(([name, value]) => {
    fireEvent.change(campo(container, name), { target: { name, value } });
  });
};

const renderModal = (props = {}) =>
  render(
    <ModalAtleta
      isOpen
      onClose={vi.fn()}
      atletaEditar={null}
      paises={paises}
      onGuardado={vi.fn()}
      {...props}
    />,
  );

beforeEach(() => {
  vi.resetAllMocks();
  consultarExistenciaAtleta.mockResolvedValue(false);
  guardarAtleta.mockResolvedValue(atletaValido);
  Swal.fire.mockResolvedValue({});
});

describe('ModalAtleta — categoría obligatoria', () => {
  it('muestra el asterisco, el error inline tras interactuar y deshabilita Guardar', () => {
    const { container } = renderModal();

    expect(screen.getByText('Categoría *')).toBeInTheDocument();
    expect(screen.queryByText('La categoría es obligatoria.')).not.toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();

    fireEvent.blur(campo(container, 'categoria'));

    expect(screen.getByText('La categoría es obligatoria.')).toBeInTheDocument();
    expect(campo(container, 'categoria')).toHaveClass('input-with-error');
  });

  it('habilita Guardar cuando todos los campos son válidos', async () => {
    const { container } = renderModal();

    llenar(container);

    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });
});

describe('ModalAtleta — pre-chequeo de ID', () => {
  it('muestra error de ID existente cuando GET responde 200', async () => {
    consultarExistenciaAtleta.mockResolvedValue(true);
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'numId'));

    expect(await screen.findByText('Ya existe un atleta con este ID.')).toBeInTheDocument();
    expect(consultarExistenciaAtleta).toHaveBeenCalledWith('98010112345');
    expect(botonGuardar()).toBeDisabled();
  });

  it('no muestra error cuando GET responde 404', async () => {
    consultarExistenciaAtleta.mockResolvedValue(false);
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'numId'));

    await waitFor(() => expect(consultarExistenciaAtleta).toHaveBeenCalled());
    expect(screen.queryByText('Ya existe un atleta con este ID.')).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('no bloquea el guardado ante un fallo de red', async () => {
    consultarExistenciaAtleta.mockRejectedValue(new TypeError('Failed to fetch'));
    const { container } = renderModal();

    llenar(container);
    fireEvent.blur(campo(container, 'numId'));

    await waitFor(() => expect(consultarExistenciaAtleta).toHaveBeenCalled());
    expect(screen.queryByText('Ya existe un atleta con este ID.')).not.toBeInTheDocument();
    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });

  it('no consulta la existencia si el formato del ID es inválido', async () => {
    const { container } = renderModal();

    llenar(container, { numId: '123' });
    fireEvent.blur(campo(container, 'numId'));

    await waitFor(() =>
      expect(screen.getByText('El ID debe tener exactamente 11 dígitos.')).toBeInTheDocument(),
    );
    expect(consultarExistenciaAtleta).not.toHaveBeenCalled();
  });
});

describe('ModalAtleta — envío', () => {
  it('aplica trim al payload antes de guardar', async () => {
    const { container } = renderModal();

    llenar(container, {
      nombre: '  Ana  ',
      apellidos: '  Pérez  ',
      contacto: '  555-1234  ',
    });

    fireEvent.click(botonGuardar());

    await waitFor(() => expect(guardarAtleta).toHaveBeenCalledTimes(1));
    const [payload, esEdicion] = guardarAtleta.mock.calls[0];
    expect(esEdicion).toBe(false);
    expect(payload).toMatchObject({
      numId: '98010112345',
      nombre: 'Ana',
      apellidos: 'Pérez',
      contacto: '555-1234',
      categoria: 'Amateur',
      sexo: 'F',
      pais: { id: 'CU' },
    });
  });

  it('muestra el error del servidor, mantiene el modal abierto y no muestra éxito', async () => {
    guardarAtleta.mockRejectedValue(new Error('Ya existe un atleta con el ID 98010112345.'));
    const onClose = vi.fn();
    const { container } = renderModal({ onClose });

    llenar(container);
    fireEvent.click(botonGuardar());

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Error del Servidor',
        'Ya existe un atleta con el ID 98010112345.',
        'error',
      ),
    );
    expect(onClose).not.toHaveBeenCalled();
    expect(Swal.fire).not.toHaveBeenCalledWith(
      '¡Éxito!',
      expect.anything(),
      'success',
    );
    expect(screen.getByText('Nuevo Atleta')).toBeInTheDocument();
  });
});

describe('ModalAtleta — edición', () => {
  const atletaHeredado = {
    numId: '123',
    nombre: 'Luis',
    apellidos: 'Gómez',
    fechaNacimiento: '1990-01-01',
    sexo: null,
    contacto: null,
    categoria: null,
    pais: { id: 'CU', nombre: 'Cuba' },
  };

  it('deshabilita el ID y no valida su formato ni duplicados', async () => {
    const { container } = renderModal({ atletaEditar: atletaHeredado });

    const id = campo(container, 'numId');
    expect(id).toBeDisabled();

    fireEvent.blur(id);

    expect(consultarExistenciaAtleta).not.toHaveBeenCalled();
    expect(
      screen.queryByText('El ID debe tener exactamente 11 dígitos.'),
    ).not.toBeInTheDocument();
  });

  it('exige completar categoría, contacto y sexo heredados en NULL', async () => {
    const { container } = renderModal({ atletaEditar: atletaHeredado });

    fireEvent.blur(campo(container, 'sexo'));
    fireEvent.blur(campo(container, 'contacto'));
    fireEvent.blur(campo(container, 'categoria'));

    expect(screen.getByText('La categoría es obligatoria.')).toBeInTheDocument();
    expect(screen.getByText('El sexo es obligatorio.')).toBeInTheDocument();
    expect(screen.getByText('El contacto es obligatorio.')).toBeInTheDocument();
    expect(botonGuardar()).toBeDisabled();

    fireEvent.change(campo(container, 'sexo'), { target: { name: 'sexo', value: 'M' } });
    fireEvent.change(campo(container, 'contacto'), {
      target: { name: 'contacto', value: '555-1234' },
    });
    fireEvent.change(campo(container, 'categoria'), {
      target: { name: 'categoria', value: 'Amateur' },
    });

    await waitFor(() => expect(botonGuardar()).not.toBeDisabled());
  });
});
