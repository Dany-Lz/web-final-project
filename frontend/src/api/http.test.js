import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  AVISO_CORREO_NO_CONFIRMADO,
  EVENTO_AVISO_CORREO,
  fetchAutenticado,
} from './http';
import { CLAVE_SESION } from '../auth/sesion';
import { establecerIdiomaActual } from '../i18n/idiomaActual.js';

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
  establecerIdiomaActual('es');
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

  it('traduce los mensajes conocidos del backend', async () => {
    establecerIdiomaActual('en');
    fetch.mockResolvedValue(respuesta({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'A server error occurred.',
    );
  });

  it('conserva en español los mensajes desconocidos del backend', async () => {
    establecerIdiomaActual('en');
    fetch.mockResolvedValue(respuesta({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Mensaje sin traducción.' }),
    }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'Mensaje sin traducción.',
    );
  });

  it('traduce el mensaje de sesión expirada', async () => {
    establecerIdiomaActual('en');
    fetch.mockResolvedValue(respuesta({ ok: false, status: 401 }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'Your session expired. Sign in again.',
    );
  });

  it('traduce el mensaje de acceso denegado', async () => {
    establecerIdiomaActual('en');
    fetch.mockResolvedValue(respuesta({ ok: false, status: 403 }));

    await expect(fetchAutenticado('/api/atletas')).rejects.toThrow(
      'Access is denied.',
    );
  });

  it('traduce el mensaje de error de red', async () => {
    establecerIdiomaActual('en');
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(fetchAutenticado('/api/atletas')).rejects.toMatchObject({
      message: 'Could not connect to the server.',
      status: 0,
    });
  });

  it('emite el aviso de correo no confirmado sin alterar la respuesta', async () => {
    const manejador = vi.fn();
    window.addEventListener(EVENTO_AVISO_CORREO, manejador);
    fetch.mockResolvedValue(respuesta({
      headers: {
        get: (nombre) =>
          nombre === 'X-Aviso-Correo'
            ? AVISO_CORREO_NO_CONFIRMADO
            : null,
      },
    }));

    const res = await fetchAutenticado('/api/atletas');

    expect(manejador).toHaveBeenCalledTimes(1);
    expect(manejador.mock.calls[0][0].detail).toEqual({
      tipo: AVISO_CORREO_NO_CONFIRMADO,
    });
    expect(res.ok).toBe(true);
    window.removeEventListener(EVENTO_AVISO_CORREO, manejador);
  });

  it('no emite el aviso cuando el header no confirma el fallo', async () => {
    const manejador = vi.fn();
    window.addEventListener(EVENTO_AVISO_CORREO, manejador);
    fetch.mockResolvedValue(respuesta({
      headers: { get: () => 'otro-valor' },
    }));

    await fetchAutenticado('/api/atletas');

    expect(manejador).not.toHaveBeenCalled();
    window.removeEventListener(EVENTO_AVISO_CORREO, manejador);
  });
});
