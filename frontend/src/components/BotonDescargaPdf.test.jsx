import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import BotonDescargaPdf, { MENSAJE_ERROR_PDF } from './BotonDescargaPdf';

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

describe('BotonDescargaPdf', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    Swal.fire.mockResolvedValue({});
  });

  it('muestra el texto y ejecuta la generación del PDF', async () => {
    const alGenerar = vi.fn();
    const usuario = userEvent.setup();

    render(<BotonDescargaPdf alGenerar={alGenerar} />);

    await usuario.click(screen.getByRole('button', { name: 'Descargar PDF' }));

    expect(alGenerar).toHaveBeenCalledTimes(1);
    expect(Swal.fire).not.toHaveBeenCalled();
  });

  it('no ejecuta nada cuando está deshabilitado', async () => {
    const alGenerar = vi.fn();
    const usuario = userEvent.setup();

    render(<BotonDescargaPdf deshabilitado alGenerar={alGenerar} />);

    const boton = screen.getByRole('button', { name: 'Descargar PDF' });
    expect(boton).toBeDisabled();

    await usuario.click(boton);
    expect(alGenerar).not.toHaveBeenCalled();
  });

  it('avisa con el mensaje exacto cuando falla la generación', async () => {
    const alGenerar = vi.fn().mockRejectedValue(new Error('sin memoria'));
    const usuario = userEvent.setup();

    render(<BotonDescargaPdf alGenerar={alGenerar} />);

    await usuario.click(screen.getByRole('button', { name: 'Descargar PDF' }));

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith('Error', MENSAJE_ERROR_PDF, 'error'),
    );
    expect(MENSAJE_ERROR_PDF).toBe('No se pudo generar el PDF. Intente nuevamente.');
    expect(screen.getByRole('button', { name: 'Descargar PDF' })).toBeEnabled();
  });

  it('permite personalizar la etiqueta del botón', () => {
    render(<BotonDescargaPdf etiqueta="Descargar reporte" alGenerar={vi.fn()} />);

    expect(
      screen.getByRole('button', { name: 'Descargar reporte' }),
    ).toBeInTheDocument();
  });
});
