import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  consultarExistenciaPais,
  eliminarPais,
  guardarPais,
  obtenerPais,
  obtenerPaises,
} from './paisApi';

describe('obtenerPaises', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el listado y devuelve los países', async () => {
    const paises = [{ id: 'CUB', nombre: 'Cuba' }];
    fetch.mockResolvedValue({ ok: true, json: async () => paises });

    await expect(obtenerPaises()).resolves.toEqual(paises);
    expect(fetch).toHaveBeenCalledWith('/api/paises');
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      json: async () => ({ mensaje: 'No se pudo cargar el listado.' }),
    });

    await expect(obtenerPaises()).rejects.toThrow('No se pudo cargar el listado.');
  });
});

describe('obtenerPais', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el país por su ID', async () => {
    const pais = { id: 'CUB', nombre: 'Cuba' };
    fetch.mockResolvedValue({ ok: true, json: async () => pais });

    await expect(obtenerPais('CUB')).resolves.toEqual(pais);
    expect(fetch).toHaveBeenCalledWith('/api/paises/CUB');
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({ mensaje: 'No existe un país con el ID XYZ.' }),
    });

    await expect(obtenerPais('XYZ')).rejects.toThrow(
      'No existe un país con el ID XYZ.',
    );
  });
});

describe('consultarExistenciaPais', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el país por su ID y devuelve true con 200', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200 });

    const existe = await consultarExistenciaPais('CUB');

    expect(existe).toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/paises/CUB');
  });

  it('devuelve false cuando el servidor responde 404', async () => {
    fetch.mockResolvedValue({ ok: false, status: 404 });

    await expect(consultarExistenciaPais('CUB')).resolves.toBe(false);
  });

  it('propaga el mensaje del servidor ante otros errores', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    });

    await expect(consultarExistenciaPais('CUB')).rejects.toThrow(
      'Ocurrió un error en el servidor.',
    );
  });

  it('rechaza cuando falla la red', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(consultarExistenciaPais('CUB')).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('guardarPais', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear un país', async () => {
    const pais = { id: 'CUB', nombre: 'Cuba' };
    fetch.mockResolvedValue({ ok: true, json: async () => pais });

    await expect(guardarPais(pais, false)).resolves.toEqual(pais);
    expect(fetch).toHaveBeenCalledWith(
      '/api/paises',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      }),
    );
  });

  it('usa PUT con el ID en la URL al editar', async () => {
    const pais = { id: 'CUB', nombre: 'República de Cuba' };
    fetch.mockResolvedValue({ ok: true, json: async () => pais });

    await guardarPais(pais, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/paises/CUB',
      expect.objectContaining({ method: 'PUT' }),
    );
  });

  it('propaga el mensaje del servidor al rechazar el alta', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ mensaje: 'Ya existe un país con ese nombre.' }),
    });

    await expect(
      guardarPais({ id: 'CUB', nombre: 'Cuba' }, false),
    ).rejects.toThrow('Ya existe un país con ese nombre.');
  });
});

describe('eliminarPais', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarPais('CUB')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/paises/CUB', { method: 'DELETE' });
  });

  it('propaga el mensaje del trigger ante dependencias', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'No se puede eliminar el país porque tiene atletas asociados.',
      }),
    });

    await expect(eliminarPais('CUB')).rejects.toThrow(
      'No se puede eliminar el país porque tiene atletas asociados.',
    );
  });
});
