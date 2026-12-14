import { fireEvent, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import {
  cambiarEstado,
  cambiarRol,
  crearUsuario,
  obtenerUsuarios,
  resetearClave,
} from '../api/usuarioApi';
import { renderConSesion } from '../test/renderConSesion';
import ListadoUsuarios from './ListadoUsuarios';

vi.mock('../api/usuarioApi', () => ({
  obtenerUsuarios: vi.fn(),
  crearUsuario: vi.fn(),
  cambiarRol: vi.fn(),
  cambiarEstado: vi.fn(),
  resetearClave: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const cuentas = [
  { id: 1, usuario: 'ana', correo: 'ana@example.com', rol: 'CONSULTOR', activo: true },
  { id: 2, usuario: 'luis', correo: 'luis@example.com', rol: 'ORGANIZADOR', activo: false },
];

beforeEach(() => {
  vi.resetAllMocks();
  obtenerUsuarios.mockResolvedValue(cuentas);
  crearUsuario.mockResolvedValue({
    id: 3,
    usuario: 'nuevo',
    correo: 'nuevo@example.com',
    rol: 'CONSULTOR',
    activo: true,
  });
  cambiarRol.mockResolvedValue(cuentas[0]);
  cambiarEstado.mockResolvedValue(cuentas[1]);
  resetearClave.mockResolvedValue(undefined);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoUsuarios', () => {
  it('lista las cuentas con usuario, correo, rol y estado', async () => {
    renderConSesion(<ListadoUsuarios />);

    expect(await screen.findByText('ana@example.com')).toBeInTheDocument();
    expect(screen.getByText('luis@example.com')).toBeInTheDocument();
    expect(screen.getByLabelText('Rol de ana')).toHaveValue('CONSULTOR');
    expect(screen.getByText('Activo')).toBeInTheDocument();
    expect(screen.getByText('Inactivo')).toBeInTheDocument();
  });

  it('crea una cuenta desde el modal', async () => {
    renderConSesion(<ListadoUsuarios />);
    await screen.findByText('ana@example.com');

    fireEvent.click(screen.getByRole('button', { name: 'Nuevo Usuario' }));

    fireEvent.change(document.querySelector('[name="usuario"]'), {
      target: { value: '  nuevo  ' },
    });
    fireEvent.change(document.querySelector('[name="correo"]'), {
      target: { value: 'nuevo@example.com' },
    });
    fireEvent.change(document.querySelector('[name="clave"]'), {
      target: { value: 'clave1234' },
    });
    fireEvent.change(document.querySelector('[name="rol"]'), {
      target: { value: 'ORGANIZADOR' },
    });

    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(crearUsuario).toHaveBeenCalledWith({
        usuario: 'nuevo',
        correo: 'nuevo@example.com',
        clave: 'clave1234',
        rol: 'ORGANIZADOR',
      }),
    );
  });

  it('cambia el rol de una cuenta con el selector', async () => {
    renderConSesion(<ListadoUsuarios />);
    await screen.findByText('ana@example.com');

    fireEvent.change(screen.getByLabelText('Rol de ana'), {
      target: { value: 'ORGANIZADOR' },
    });

    await waitFor(() => expect(cambiarRol).toHaveBeenCalledWith(1, 'ORGANIZADOR'));
  });

  it('desactiva una cuenta tras confirmar', async () => {
    renderConSesion(<ListadoUsuarios />);
    await screen.findByText('ana@example.com');

    fireEvent.click(screen.getAllByTitle('Desactivar')[0]);

    await waitFor(() => expect(cambiarEstado).toHaveBeenCalledWith(1, false));
  });

  it('activa una cuenta tras confirmar', async () => {
    renderConSesion(<ListadoUsuarios />);
    await screen.findByText('luis@example.com');

    fireEvent.click(screen.getByTitle('Activar'));

    await waitFor(() => expect(cambiarEstado).toHaveBeenCalledWith(2, true));
  });

  it('resetea la contraseña de una cuenta', async () => {
    renderConSesion(<ListadoUsuarios />);
    await screen.findByText('ana@example.com');

    fireEvent.click(screen.getAllByTitle('Resetear contraseña')[0]);
    fireEvent.change(document.querySelector('input[type="password"]'), {
      target: { value: 'nuevaClave1' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    await waitFor(() =>
      expect(resetearClave).toHaveBeenCalledWith(1, 'nuevaClave1'),
    );
  });

  it('muestra el error del servidor al listar', async () => {
    obtenerUsuarios.mockRejectedValue(new Error('No autorizado'));

    renderConSesion(<ListadoUsuarios />);

    expect(await screen.findByText('No autorizado')).toBeInTheDocument();
  });
});
