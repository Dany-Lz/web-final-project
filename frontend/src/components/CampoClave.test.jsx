import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import CampoClave from './CampoClave';

const propsBase = {
  id: 'clave',
  name: 'clave',
  label: 'Contraseña',
  value: 'secreto',
  onChange: () => {},
  autoComplete: 'current-password',
};

describe('CampoClave', () => {
  it('muestra la contraseña oculta por defecto', () => {
    render(<CampoClave {...propsBase} />);

    const input = screen.getByLabelText('Contraseña');
    const boton = screen.getByRole('button', { name: 'Mostrar contraseña' });

    expect(input).toHaveAttribute('type', 'password');
    expect(boton).toHaveAttribute('type', 'button');
    expect(boton).toHaveAttribute('aria-pressed', 'false');
    expect(boton).toHaveAttribute('aria-controls', 'clave');
  });

  it('muestra el texto y actualiza el control al activar la visibilidad', () => {
    render(<CampoClave {...propsBase} />);

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'text');
    expect(
      screen.getByRole('button', { name: 'Ocultar contraseña' }),
    ).toHaveAttribute('aria-pressed', 'true');
  });

  it('vuelve a ocultar el texto al desactivar la visibilidad', () => {
    render(<CampoClave {...propsBase} />);

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    fireEvent.click(screen.getByRole('button', { name: 'Ocultar contraseña' }));

    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'password');
    expect(
      screen.getByRole('button', { name: 'Mostrar contraseña' }),
    ).toHaveAttribute('aria-pressed', 'false');
  });

  it('mantiene el valor escrito al alternar la visibilidad', () => {
    render(<CampoClave {...propsBase} />);

    const input = screen.getByLabelText('Contraseña');
    expect(input).toHaveValue('secreto');

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(screen.getByLabelText('Contraseña')).toHaveValue('secreto');
  });

  it('no envía el formulario al alternar la visibilidad', () => {
    const alEnviar = vi.fn();
    render(
      <form onSubmit={alEnviar}>
        <CampoClave {...propsBase} />
      </form>,
    );

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));

    expect(alEnviar).not.toHaveBeenCalled();
  });

  it('mantiene independientes dos campos del mismo formulario', () => {
    render(
      <form>
        <CampoClave
          id="clave-actual"
          name="claveActual"
          label="Contraseña actual"
          value="actual"
          onChange={() => {}}
        />
        <CampoClave
          id="clave-nueva"
          name="claveNueva"
          label="Contraseña nueva"
          value="nueva"
          onChange={() => {}}
        />
      </form>,
    );

    const [mostrarActual] = screen.getAllByRole('button', {
      name: 'Mostrar contraseña',
    });
    fireEvent.click(mostrarActual);

    expect(screen.getByLabelText('Contraseña actual')).toHaveAttribute('type', 'text');
    expect(screen.getByLabelText('Contraseña nueva')).toHaveAttribute('type', 'password');
  });

  it('vuelve a mostrarse oculto al reabrir el formulario', () => {
    function Formulario({ abierto }) {
      return abierto ? <CampoClave {...propsBase} /> : null;
    }

    const { rerender } = render(<Formulario abierto />);

    fireEvent.click(screen.getByRole('button', { name: 'Mostrar contraseña' }));
    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'text');

    rerender(<Formulario abierto={false} />);
    rerender(<Formulario abierto />);

    expect(screen.getByLabelText('Contraseña')).toHaveAttribute('type', 'password');
    expect(
      screen.getByRole('button', { name: 'Mostrar contraseña' }),
    ).toHaveAttribute('aria-pressed', 'false');
  });
});
