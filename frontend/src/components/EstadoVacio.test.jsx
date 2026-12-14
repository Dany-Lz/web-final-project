import { render, screen } from '@testing-library/react';
import { Users } from 'lucide-react';
import { describe, expect, it } from 'vitest';
import EstadoVacio from './EstadoVacio';

describe('EstadoVacio', () => {
  it('muestra el mensaje y el icono', () => {
    const { container } = render(
      <EstadoVacio icono={Users} mensaje="No se encontraron atletas." />,
    );

    expect(screen.getByText('No se encontraron atletas.')).toBeInTheDocument();
    expect(container.querySelector('svg')).toBeInTheDocument();
  });

  it('usa el colSpan indicado dentro de una tabla', () => {
    const { container } = render(
      <table>
        <tbody>
          <EstadoVacio
            colSpan={6}
            icono={Users}
            mensaje="No se encontraron atletas."
          />
        </tbody>
      </table>,
    );

    expect(container.querySelector('td')).toHaveAttribute('colspan', '6');
  });

  it('muestra el detalle cuando se proporciona', () => {
    render(
      <EstadoVacio
        icono={Users}
        mensaje="No hay resultados."
        detalle="Prueba con otro criterio."
      />,
    );

    expect(screen.getByText('No hay resultados.')).toBeInTheDocument();
    expect(screen.getByText('Prueba con otro criterio.')).toBeInTheDocument();
  });
});
