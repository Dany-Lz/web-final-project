import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { crearUsuario } from '../api/usuarioApi';
import ModalUsuario from './ModalUsuario';

vi.mock('../api/usuarioApi', () => ({
  crearUsuario: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const propsBase = {
  isOpen: true,
  onClose: vi.fn(),
  onGuardado: vi.fn(),
};

beforeEach(() => {
  vi.resetAllMocks();
});

describe('ModalUsuario', () => {
  it('muestra la contraseña oculta y permite alternarla sin enviar', () => {
    render(<ModalUsuario {...propsBase} />);

    const clave = screen.getByLabelText('Contraseña *');
    fireEvent.change(clave, { target: { value: 'secreto123' } });

    expect(clave).toHaveAttribute('type', 'password');

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(screen.getByLabelText('Contraseña *')).toHaveAttribute('type', 'text');
    expect(screen.getByLabelText('Contraseña *')).toHaveValue('secreto123');
    expect(crearUsuario).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));

    expect(screen.getByLabelText('Contraseña *')).toHaveAttribute('type', 'password');
    expect(screen.getByLabelText('Contraseña *')).toHaveValue('secreto123');
    expect(crearUsuario).not.toHaveBeenCalled();
  });

  it('vuelve a mostrar la contraseña oculta al cerrar y reabrir', () => {
    const { rerender } = render(<ModalUsuario {...propsBase} />);

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    expect(screen.getByLabelText('Contraseña *')).toHaveAttribute('type', 'text');

    rerender(<ModalUsuario {...propsBase} isOpen={false} />);
    rerender(<ModalUsuario {...propsBase} />);

    expect(screen.getByLabelText('Contraseña *')).toHaveAttribute('type', 'password');
  });
});
