import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cambiarClave, login, logout } from './authApi';
import { CLAVE_SESION } from '../auth/sesion';

beforeEach(() => {
  vi.stubGlobal('fetch', vi.fn());
  localStorage.clear();
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  localStorage.clear();
});

describe('login', () => {
  it('envía las credenciales y devuelve la sesión', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        token: 'token-1',
        usuario: 'ana',
        correo: 'ana@example.com',
        rol: 'CONSULTOR',
      }),
    });

    const sesion = await login({ usuario: 'ana', clave: 'clave1234' });

    expect(sesion.usuario).toBe('ana');
    expect(fetch).toHaveBeenCalledWith(
      '/api/auth/login',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ usuario: 'ana', clave: 'clave1234' }),
      }),
    );
  });

  it('propaga el mensaje genérico de credenciales inválidas', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 401,
      json: async () => ({ mensaje: 'Credenciales inválidas.' }),
    });

    await expect(login({ usuario: 'ana', clave: 'mala' })).rejects.toThrow(
      'Credenciales inválidas.',
    );
  });
});

describe('logout', () => {
  it('envía el token y no requiere cuerpo de respuesta', async () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'abc' }));
    fetch.mockResolvedValue({
      ok: true,
      status: 204,
      headers: { get: () => null },
    });

    await logout();

    const opciones = fetch.mock.calls[0][1];
    expect(fetch.mock.calls[0][0]).toBe('/api/auth/logout');
    expect(opciones.method).toBe('POST');
    expect(opciones.headers.get('Authorization')).toBe('Bearer abc');
  });
});

describe('cambiarClave', () => {
  it('envía la clave actual y la nueva con autenticación', async () => {
    localStorage.setItem(CLAVE_SESION, JSON.stringify({ token: 'abc' }));
    fetch.mockResolvedValue({
      ok: true,
      status: 204,
      headers: { get: () => null },
    });

    await cambiarClave({ claveActual: 'vieja1234', claveNueva: 'nueva1234' });

    const [url, opciones] = fetch.mock.calls[0];
    expect(url).toBe('/api/auth/cambiar-clave');
    expect(opciones.headers.get('Authorization')).toBe('Bearer abc');
    expect(JSON.parse(opciones.body)).toEqual({
      claveActual: 'vieja1234',
      claveNueva: 'nueva1234',
    });
  });
});
