import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  consultarExistenciaEntrenador,
  eliminarEntrenador,
  guardarEntrenador,
  obtenerEntrenador,
  obtenerEntrenadores,
  obtenerTodosLosEntrenadores,
} from './entrenadorApi';

const MENSAJE_RED = 'No se pudo conectar con el servidor.';

describe('obtenerEntrenadores', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('construye la query con page, size y busqueda', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [],
        page: 2,
        size: 10,
        totalElements: 0,
        totalPages: 0,
      }),
    });

    await obtenerEntrenadores({ page: 2, size: 10, busqueda: 'Muñoz' });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/entrenadores?page=2&size=10&busqueda=Mu%C3%B1oz',
    );
  });

  it('omite busqueda cuando está vacía o solo tiene espacios', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [],
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
      }),
    });

    await obtenerEntrenadores({ page: 0, size: 10, busqueda: '   ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/entrenadores?page=0&size=10');
  });

  it('usa page 0 y size 10 por defecto', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [],
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
      }),
    });

    await obtenerEntrenadores();

    expect(fetch.mock.calls[0][0]).toBe('/api/entrenadores?page=0&size=10');
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      json: async () => ({
        mensaje: 'Los parámetros de paginación no son válidos.',
      }),
    });

    await expect(obtenerEntrenadores({ page: -1 })).rejects.toThrow(
      'Los parámetros de paginación no son válidos.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerEntrenadores()).rejects.toThrow(MENSAJE_RED);
  });
});

describe('obtenerEntrenador', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el entrenador por su CI', async () => {
    const entrenador = {
      ci: '75031000001',
      nombre: 'Ana',
      apellidos: 'Pérez',
      direccion: null,
      inscripcionesAsociadas: 2,
    };
    fetch.mockResolvedValue({ ok: true, json: async () => entrenador });

    await expect(obtenerEntrenador('75031000001')).resolves.toEqual(entrenador);
    expect(fetch).toHaveBeenCalledWith('/api/entrenadores/75031000001');
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje: 'No existe un entrenador con el CI 75031000001.',
      }),
    });

    await expect(obtenerEntrenador('75031000001')).rejects.toThrow(
      'No existe un entrenador con el CI 75031000001.',
    );
  });
});

describe('consultarExistenciaEntrenador', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('devuelve true cuando el servidor responde 200', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200 });

    await expect(consultarExistenciaEntrenador('75031000001')).resolves.toBe(
      true,
    );
    expect(fetch).toHaveBeenCalledWith('/api/entrenadores/75031000001');
  });

  it('devuelve false cuando el servidor responde 404', async () => {
    fetch.mockResolvedValue({ ok: false, status: 404 });

    await expect(consultarExistenciaEntrenador('75031000001')).resolves.toBe(
      false,
    );
  });

  it('propaga el mensaje del servidor ante otros errores', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error inesperado en el servidor.' }),
    });

    await expect(
      consultarExistenciaEntrenador('75031000001'),
    ).rejects.toThrow('Ocurrió un error inesperado en el servidor.');
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(consultarExistenciaEntrenador('75031000001')).rejects.toThrow(
      MENSAJE_RED,
    );
  });
});

describe('guardarEntrenador', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear un entrenador', async () => {
    const entrenador = {
      ci: '75031000001',
      nombre: 'Ana',
      apellidos: 'Pérez',
      direccion: 'Calle 1',
    };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...entrenador, inscripcionesAsociadas: 0 }),
    });

    await expect(guardarEntrenador(entrenador, false)).resolves.toEqual({
      ...entrenador,
      inscripcionesAsociadas: 0,
    });
    expect(fetch).toHaveBeenCalledWith(
      '/api/entrenadores',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(entrenador),
      }),
    );
  });

  it('usa PUT con el CI en la URL al editar', async () => {
    const entrenador = {
      ci: '75031000001',
      nombre: 'Ana Nueva',
      apellidos: 'Pérez',
      direccion: null,
    };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...entrenador, inscripcionesAsociadas: 2 }),
    });

    await guardarEntrenador(entrenador, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/entrenadores/75031000001',
      expect.objectContaining({ method: 'PUT' }),
    );
  });

  it('propaga el mensaje de CI duplicado del servidor', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'Ya existe un entrenador con el CI 75031000001.',
      }),
    });

    await expect(
      guardarEntrenador(
        { ci: '75031000001', nombre: 'Ana', apellidos: 'Pérez' },
        false,
      ),
    ).rejects.toThrow('Ya existe un entrenador con el CI 75031000001.');
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(
      guardarEntrenador(
        { ci: '75031000001', nombre: 'Ana', apellidos: 'Pérez' },
        false,
      ),
    ).rejects.toThrow(MENSAJE_RED);
  });
});

describe('eliminarEntrenador', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarEntrenador('75031000001')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/entrenadores/75031000001', {
      method: 'DELETE',
    });
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje: 'No existe un entrenador con el CI 75031000001.',
      }),
    });

    await expect(eliminarEntrenador('75031000001')).rejects.toThrow(
      'No existe un entrenador con el CI 75031000001.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(eliminarEntrenador('75031000001')).rejects.toThrow(MENSAJE_RED);
  });
});

describe('obtenerTodosLosEntrenadores', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  const entrenador = {
    ci: '75031000001',
    nombre: 'Pedro',
    apellidos: 'Entrenador',
    direccion: 'Calle 1',
  };

  it('devuelve los entrenadores de una sola página', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [entrenador],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
      }),
    });

    await expect(obtenerTodosLosEntrenadores()).resolves.toEqual([entrenador]);
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/entrenadores?page=0&size=100',
    );
  });

  it('recorre todas las páginas y concatena los resultados', async () => {
    const segundo = { ...entrenador, ci: '75031000002' };
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          content: [entrenador],
          page: 0,
          size: 100,
          totalElements: 2,
          totalPages: 2,
        }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          content: [segundo],
          page: 1,
          size: 100,
          totalElements: 2,
          totalPages: 2,
        }),
      });

    await expect(obtenerTodosLosEntrenadores()).resolves.toEqual([
      entrenador,
      segundo,
    ]);
    expect(fetch.mock.calls[0][0]).toBe('/api/entrenadores?page=0&size=100');
    expect(fetch.mock.calls[1][0]).toBe('/api/entrenadores?page=1&size=100');
  });

  it('reenvía la señal de cancelación', async () => {
    const controller = new AbortController();
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [],
        page: 0,
        size: 100,
        totalElements: 0,
        totalPages: 0,
      }),
    });

    await obtenerTodosLosEntrenadores({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/entrenadores?page=0&size=100', {
      signal: controller.signal,
    });
  });
});
