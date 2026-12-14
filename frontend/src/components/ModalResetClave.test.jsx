import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { resetearClave } from '../api/usuarioApi';
import ModalResetClave from './ModalResetClave';

vi.mock('../api/usuarioApi', () => ({
  resetearClave: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const usuario = { id: 7, usuario: 'ana' };

const propsBase = {
  isOpen: true,
  usuario,
  onClose: vi.fn(),
  onGuardado: vi.fn(),
};

beforeEach(() => {
  vi.resetAllMocks();
});

describe('ModalResetClave', () => {
  it('muestra la contraseña oculta y permite alternarla sin enviar', () => {
    render(<ModalResetClave {...propsBase} />);

    const clave = screen.getByLabelText('Nueva contraseña *');
    fireEvent.change(clave, { target: { value: 'secreto123' } });

    expect(clave).toHaveAttribute('type', 'password');

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(screen.getByLabelText('Nueva contraseña *')).toHaveAttribute(
      'type',
      'text',
    );
    expect(screen.getByLabelText('Nueva contraseña *')).toHaveValue(
      'secreto123',
    );
    expect(resetearClave).not.toHaveBeenCalled();

    fireEvent.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));

    expect(screen.getByLabelText('Nueva contraseña *')).toHaveAttribute(
      'type',
      'password',
    );
    expect(screen.getByLabelText('Nueva contraseña *')).toHaveValue(
      'secreto123',
    );
    expect(resetearClave).not.toHaveBeenCalled();
  });

  it('vuelve a mostrar la contraseña oculta al cerrar y reabrir', () => {
    const { rerender } = render(<ModalResetClave {...propsBase} />);

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    expect(screen.getByLabelText('Nueva contraseña *')).toHaveAttribute(
      'type',
      'text',
    );

    rerender(<ModalResetClave {...propsBase} isOpen={false} />);
    rerender(<ModalResetClave {...propsBase} />);

    expect(screen.getByLabelText('Nueva contraseña *')).toHaveAttribute(
      'type',
      'password',
    );
  });
});
