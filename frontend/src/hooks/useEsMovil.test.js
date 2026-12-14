import { act, renderHook } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import useEsMovil from './useEsMovil.js';

function simularMatchMedia(inicial) {
  let escucharCambio;

  const consulta = {
    matches: inicial,
    media: '(max-width: 767px), (max-width: 1024px) and (max-height: 520px) and (orientation: landscape)',
    addEventListener: vi.fn((evento, callback) => {
      if (evento === 'change') {
        escucharCambio = callback;
      }
    }),
    removeEventListener: vi.fn(),
  };

  window.matchMedia = vi.fn(() => consulta);

  return {
    consulta,
    emitir: (matches) => {
      consulta.matches = matches;
      act(() => escucharCambio({ matches }));
    },
  };
}

afterEach(() => {
  delete window.matchMedia;
});

describe('useEsMovil', () => {
  it('devuelve false cuando no existe matchMedia', () => {
    const { result } = renderHook(() => useEsMovil());

    expect(result.current).toBe(false);
  });

  it('detecta la interfaz móvil o landscape compacta inicial', () => {
    simularMatchMedia(true);

    const { result } = renderHook(() => useEsMovil());

    expect(window.matchMedia).toHaveBeenCalledWith(
      '(max-width: 767px), (max-width: 1024px) and (max-height: 520px) and (orientation: landscape)',
    );
    expect(result.current).toBe(true);
  });

  it('reacciona a los cambios de ancho', () => {
    const { emitir, consulta } = simularMatchMedia(false);

    const { result } = renderHook(() => useEsMovil());
    expect(result.current).toBe(false);

    emitir(true);
    expect(result.current).toBe(true);

    emitir(false);
    expect(result.current).toBe(false);
    expect(consulta.addEventListener).toHaveBeenCalledWith(
      'change',
      expect.any(Function),
    );
  });

  it('elimina el listener al desmontar', () => {
    const { consulta } = simularMatchMedia(true);

    const { unmount } = renderHook(() => useEsMovil());
    unmount();

    expect(consulta.removeEventListener).toHaveBeenCalledWith(
      'change',
      expect.any(Function),
    );
  });
});
