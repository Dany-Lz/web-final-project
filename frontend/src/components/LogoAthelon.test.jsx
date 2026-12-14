import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import LogoAthelon from './LogoAthelon';

describe('LogoAthelon', () => {
  it('expone nombre accesible, tamaño y clase', () => {
    render(<LogoAthelon size={44} title="Athelon" className="mi-logo" />);

    const logo = screen.getByRole('img', { name: 'Athelon' });

    expect(logo).toHaveAttribute('width', '44');
    expect(logo).toHaveAttribute('height', '44');
    expect(logo).toHaveAttribute('viewBox', '0 0 48 48');
    expect(logo).toHaveClass('logo-athelon');
    expect(logo).toHaveClass('mi-logo');
  });

  it('es decorativo cuando no recibe título', () => {
    const { container } = render(<LogoAthelon />);

    const logo = container.querySelector('svg');

    expect(logo).toHaveAttribute('aria-hidden', 'true');
    expect(logo).not.toHaveAttribute('role');
    expect(logo).not.toHaveAttribute('title');
  });
});
