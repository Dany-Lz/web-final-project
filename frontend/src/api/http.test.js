import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { fetchAutenticado } from './http';
import { CLAVE_SESION } from '../auth/sesion';

const respuesta = (opciones = {}) => ({
  ok: true,
  status: 200,
  headers: { get: () => null },
  ...opciones,
});

beforeEach(() => {
  vi.stubGlobal('fetch', vi.fn());
  localStorage.clear();
  window.history.pushState({}, '', '/');
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  localStorage.clear();
});

describe('fetchAutenticado', () => {
  it('agrega el token en la cabecera Authorization', async () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'abc' }));
    fetch.mockResolvedValue(respuesta());

    await fetchAutenticado('/api/atletas');

    const opciones = fetch.mock.calls[0][1];
    expect(opciones.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('no agrega Authorization cuando no hay sesión', async () => {
    fetch.mockResolvedValue(respuesta());

    await fetchAutenticado('/api/atletas');

    const opciones = fetch.mock.calls[0][1];
    expect(opciones?.headers?.get?.('Authorization') ?? null).toBeNull();
  });

  it('actualiza el token cuando llega X-Token-Renovado', async () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'viejo', usuario: 'ana' }));
    fetch.mockResolvedValue(respuesta({
      headers: {
        get: (nombre) => (nombre === 'X-Token-Renovado' ? 'nuevo' : null),
      },
    }));

    await fetchAutenticado('/api/atletas');

    expect(JSON.parse(localStorage.getItem(CLAVE_SESION)).token).toBe('nuevo');
  });

  it('ante 401 limpia la sesión y redirige al login', async () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'abc' }));
    fetch.mockResolvedValue(respuesta({ ok: false, status: 401 }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'Tu sesión expiró. Inicia sesión nuevamente.',
    );

    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
    expect(window.location.pathname).toBe('/login');
    expect(window.location.search).toBe('?sesion=expirada');
  });

  it('ante 403 redirige a acceso denegado', async () => {
    fetch.mockResolvedValue(respuesta({ ok: false, status: 403 }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'El acceso está denegado.',
    );

    expect(window.location.pathname).toBe('/acceso-denegado');
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue(respuesta({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'Ocurrió un error en el servidor.',
    );
  });
});
