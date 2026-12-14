import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { cambiarClave } from '../api/authApi';
import CambiarClave from './CambiarClave';

vi.mock('../api/authApi', () => ({
  cambiarClave: vi.fn(),
}));

const ETIQUETAS = [
  'Contraseña actual *',
  'Nueva contraseña *',
  'Confirmar nueva contraseña *',
];

const campo = (etiqueta) => screen.getByLabelText(etiqueta);
const botonesMostrar = () =>
  screen.getAllByRole('button', { name: 'Mostrar contraseña' });

beforeEach(() => {
  vi.resetAllMocks();
});

describe('CambiarClave', () => {
  it('muestra los tres campos ocultos por defecto', () => {
    render(<CambiarClave />);

    ETIQUETAS.forEach((etiqueta) => {
      expect(campo(etiqueta)).toHaveAttribute('type', 'password');
    });
    expect(botonesMostrar()).toHaveLength(3);
  });

  it('alterna cada campo de forma independiente', () => {
    render(<CambiarClave />);

    fireEvent.click(botonesMostrar()[0]);

    expect(campo('Contraseña actual *')).toHaveAttribute('type', 'text');
    expect(campo('Nueva contraseña *')).toHaveAttribute('type', 'password');
    expect(campo('Confirmar nueva contraseña *')).toHaveAttribute('type', 'password');

    fireEvent.click(screen.getAllByRole('button', { name: 'Mostrar contraseña' })[0]);

    expect(campo('Nueva contraseña *')).toHaveAttribute('type', 'text');
    expect(campo('Confirmar nueva contraseña *')).toHaveAttribute('type', 'password');
  });

  it('no envía el formulario ni borra los valores al alternar', () => {
    render(<CambiarClave />);

    fireEvent.change(campo('Contraseña actual *'), {
      target: { value: 'actual123' },
    });
    fireEvent.change(campo('Nueva contraseña *'), {
      target: { value: 'nueva1234' },
    });
    fireEvent.change(campo('Confirmar nueva contraseña *'), {
      target: { value: 'nueva1234' },
    });

    fireEvent.click(botonesMostrar()[0]);

    expect(campo('Contraseña actual *')).toHaveValue('actual123');
    expect(campo('Nueva contraseña *')).toHaveValue('nueva1234');
    expect(campo('Confirmar nueva contraseña *')).toHaveValue('nueva1234');
    expect(cambiarClave).not.toHaveBeenCalled();
  });

  it('conserva la validación después de alternar la visibilidad', () => {
    render(<CambiarClave />);

    fireEvent.change(campo('Contraseña actual *'), {
      target: { value: 'actual123' },
    });
    fireEvent.change(campo('Nueva contraseña *'), {
      target: { value: 'corta' },
    });
    fireEvent.change(campo('Confirmar nueva contraseña *'), {
      target: { value: 'distinta' },
    });

    fireEvent.click(botonesMostrar()[0]);
    fireEvent.click(screen.getByRole('button', { name: /Cambiar contraseña/ }));

    expect(
      screen.getByText('La contraseña debe tener entre 8 y 72 caracteres.'),
    ).toBeInTheDocument();
    expect(
      screen.getByText('La confirmación no coincide con la nueva contraseña.'),
    ).toBeInTheDocument();
    expect(cambiarClave).not.toHaveBeenCalled();
  });
});
