import { act, render } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import useInactividad from './useInactividad';

const TREINTA_MINUTOS = 30 * 60 * 1000;

function Componente({ onExpirar, activo = true }) {
  useInactividad({ onExpirar, activo });
  return null;
}

beforeEach(() => {
  vi.useFakeTimers();
});

afterEach(() => {
  vi.useRealTimers();
  vi.restoreAllMocks();
});

describe('useInactividad', () => {
  it('cierra la sesión al cumplirse 30 minutos sin actividad', () => {
    const onExpirar = vi.fn();
    render(<Componente onExpirar={onExpirar} />);

    act(() => {
      vi.advanceTimersByTime(TREINTA_MINUTOS);
    });

    expect(onExpirar).toHaveBeenCalledTimes(1);
  });

  it('reinicia el contador con la actividad del usuario', () => {
    const onExpirar = vi.fn();
    render(<Componente onExpirar={onExpirar} />);

    act(() => {
      vi.advanceTimersByTime(20 * 60 * 1000);
      window.dispatchEvent(new Event('mousemove'));
      vi.advanceTimersByTime(20 * 60 * 1000);
    });

    expect(onExpirar).not.toHaveBeenCalled();

    act(() => {
      vi.advanceTimersByTime(10 * 60 * 1000);
    });

    expect(onExpirar).toHaveBeenCalledTimes(1);
  });

  it('no programa la expiración cuando está inactivo', () => {
    const onExpirar = vi.fn();
    render(<Componente onExpirar={onExpirar} activo={false} />);

    act(() => {
      vi.advanceTimersByTime(TREINTA_MINUTOS * 2);
    });

    expect(onExpirar).not.toHaveBeenCalled();
  });
});
