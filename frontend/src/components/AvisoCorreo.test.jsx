import { act, render } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import AvisoCorreo, { TEXTO_AVISO_CORREO } from './AvisoCorreo';
import {
  AVISO_CORREO_NO_CONFIRMADO,
  EVENTO_AVISO_CORREO,
} from '../api/http';
import { COLOR_PRIMARIO } from '../utils/tema';
import { I18nProvider } from '../i18n/I18nContext.jsx';
import { CLAVE_IDIOMA } from '../i18n/idiomaActual.js';

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

describe('AvisoCorreo', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    Swal.fire.mockResolvedValue({});
    localStorage.clear();
  });

  it('muestra el aviso traducido al recibir el evento', () => {
    render(<AvisoCorreo />);

    act(() => {
      window.dispatchEvent(
        new CustomEvent(EVENTO_AVISO_CORREO, {
          detail: { tipo: AVISO_CORREO_NO_CONFIRMADO },
        }),
      );
    });

    expect(Swal.fire).toHaveBeenCalledWith({
      title: 'Envío no confirmado',
      text: TEXTO_AVISO_CORREO,
      icon: 'warning',
      confirmButtonText: 'Entendido',
      confirmButtonColor: COLOR_PRIMARIO,
    });
  });

  it('muestra el aviso en inglés cuando el idioma activo es inglés', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'en');
    render(
      <I18nProvider>
        <AvisoCorreo />
      </I18nProvider>,
    );

    act(() => {
      window.dispatchEvent(
        new CustomEvent(EVENTO_AVISO_CORREO, {
          detail: { tipo: AVISO_CORREO_NO_CONFIRMADO },
        }),
      );
    });

    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: 'Delivery not confirmed',
        text: 'The operation was saved, but the email could not be confirmed.',
        confirmButtonText: 'Understood',
      }),
    );
  });

  it('ignora eventos con otro tipo de aviso', () => {
    render(<AvisoCorreo />);

    act(() => {
      window.dispatchEvent(
        new CustomEvent(EVENTO_AVISO_CORREO, {
          detail: { tipo: 'otro' },
        }),
      );
    });

    expect(Swal.fire).not.toHaveBeenCalled();
  });

  it('deja de escuchar al desmontarse', () => {
    const { unmount } = render(<AvisoCorreo />);
    unmount();

    act(() => {
      window.dispatchEvent(
        new CustomEvent(EVENTO_AVISO_CORREO, {
          detail: { tipo: AVISO_CORREO_NO_CONFIRMADO },
        }),
      );
    });

    expect(Swal.fire).not.toHaveBeenCalled();
  });
});
