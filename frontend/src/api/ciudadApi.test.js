import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  consultarExistenciaCiudad,
  consultarUnicidadCiudad,
  eliminarCiudad,
  guardarCiudad,
  obtenerCiudad,
  obtenerCiudades,
  obtenerTodasLasCiudades,
} from './ciudadApi';

describe('obtenerCiudades', () => {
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

    await obtenerCiudades({ page: 2, size: 10, busqueda: 'Bogotá' });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/ciudades?page=2&size=10&busqueda=Bogot%C3%A1',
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

    await obtenerCiudades({ page: 0, size: 10, busqueda: '   ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/ciudades?page=0&size=10');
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

    await obtenerCiudades();

    expect(fetch.mock.calls[0][0]).toBe('/api/ciudades?page=0&size=10');
  });

  it('reenvía la señal de cancelación', async () => {
    const controller = new AbortController();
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

    await obtenerCiudades({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/ciudades?page=0&size=10', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      json: async () => ({
        mensaje: 'Los parámetros de paginación no son válidos.',
      }),
    });

    await expect(obtenerCiudades({ page: -1 })).rejects.toThrow(
      'Los parámetros de paginación no son válidos.',
    );
  });
});

describe('obtenerTodasLasCiudades', () => {
  const bogota = {
    id: 'BOG',
    nombre: 'Bogotá',
    idPais: 'COL',
    nombrePais: 'Colombia',
  };
  const medellin = {
    id: 'MED',
    nombre: 'Medellín',
    idPais: 'COL',
    nombrePais: 'Colombia',
  };
  const cali = {
    id: 'CALI',
    nombre: 'Cali',
    idPais: 'COL',
    nombrePais: 'Colombia',
  };

  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('devuelve el contenido cuando el catálogo cabe en una página', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [bogota, medellin],
        totalPages: 1,
      }),
    });

    await expect(obtenerTodasLasCiudades()).resolves.toEqual([bogota, medellin]);
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe('/api/ciudades?page=0&size=100');
  });

  it('concatena todas las páginas del catálogo', async () => {
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [bogota], totalPages: 3 }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [medellin], totalPages: 3 }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [cali], totalPages: 3 }),
      });

    await expect(obtenerTodasLasCiudades()).resolves.toEqual([
      bogota,
      medellin,
      cali,
    ]);
    expect(fetch.mock.calls.map(([url]) => url)).toEqual([
      '/api/ciudades?page=0&size=100',
      '/api/ciudades?page=1&size=100',
      '/api/ciudades?page=2&size=100',
    ]);
  });

  it('propaga el error de una página posterior', async () => {
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [bogota], totalPages: 2 }),
      })
      .mockRejectedValueOnce(new Error('Failed to fetch'));

    await expect(obtenerTodasLasCiudades()).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('obtenerCiudad', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la ciudad por su ID', async () => {
    const ciudad = {
      id: 'BOG',
      nombre: 'Bogotá',
      idPais: 'COL',
      nombrePais: 'Colombia',
    };
    fetch.mockResolvedValue({ ok: true, json: async () => ciudad });

    await expect(obtenerCiudad('BOG')).resolves.toEqual(ciudad);
    expect(fetch).toHaveBeenCalledWith('/api/ciudades/BOG');
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({ mensaje: 'No existe una ciudad con el ID ZZZ.' }),
    });

    await expect(obtenerCiudad('ZZZ')).rejects.toThrow(
      'No existe una ciudad con el ID ZZZ.',
    );
  });
});

describe('consultarExistenciaCiudad', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('devuelve true cuando el servidor responde 200', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200 });

    await expect(consultarExistenciaCiudad('BOG')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/ciudades/BOG');
  });

  it('devuelve false cuando el servidor responde 404', async () => {
    fetch.mockResolvedValue({ ok: false, status: 404 });

    await expect(consultarExistenciaCiudad('BOG')).resolves.toBe(false);
  });

  it('propaga el mensaje del servidor ante otros errores', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    });

    await expect(consultarExistenciaCiudad('BOG')).rejects.toThrow(
      'Ocurrió un error en el servidor.',
    );
  });

  it('rechaza cuando falla la red', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(consultarExistenciaCiudad('BOG')).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('consultarUnicidadCiudad', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la unicidad con nombre y país', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: true }) });

    await expect(
      consultarUnicidadCiudad({ nombre: 'Bogotá', idPais: 'COL' }),
    ).resolves.toEqual({ existe: true });
    expect(fetch).toHaveBeenCalledWith(
      '/api/ciudades/unicidad?nombre=Bogot%C3%A1&idPais=COL',
    );
  });

  it('incluye idExcluir cuando está presente', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: false }) });

    await consultarUnicidadCiudad({
      nombre: 'Bogotá',
      idPais: 'COL',
      idExcluir: 'BOG',
    });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/ciudades/unicidad?nombre=Bogot%C3%A1&idPais=COL&idExcluir=BOG',
    );
  });

  it('omite idExcluir cuando está vacío', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: false }) });

    await consultarUnicidadCiudad({
      nombre: 'Bogotá',
      idPais: 'COL',
      idExcluir: '   ',
    });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/ciudades/unicidad?nombre=Bogot%C3%A1&idPais=COL',
    );
  });

  it('propaga el mensaje de validación del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ mensaje: 'El país indicado no existe.' }),
    });

    await expect(
      consultarUnicidadCiudad({ nombre: 'Bogotá', idPais: 'XYZ' }),
    ).rejects.toThrow('El país indicado no existe.');
  });
});

describe('guardarCiudad', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear una ciudad', async () => {
    const ciudad = { id: 'BOG', nombre: 'Bogotá', idPais: 'COL' };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...ciudad, nombrePais: 'Colombia' }),
    });

    await expect(guardarCiudad(ciudad, false)).resolves.toEqual({
      ...ciudad,
      nombrePais: 'Colombia',
    });
    expect(fetch).toHaveBeenCalledWith(
      '/api/ciudades',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(ciudad),
      }),
    );
  });

  it('usa PUT con el ID en la URL al editar', async () => {
    const ciudad = { id: 'BOG', nombre: 'Santafé de Bogotá', idPais: 'COL' };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...ciudad, nombrePais: 'Colombia' }),
    });

    await guardarCiudad(ciudad, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/ciudades/BOG',
      expect.objectContaining({ method: 'PUT' }),
    );
  });

  it('propaga el mensaje del servidor al rechazar el alta', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'Ya existe una ciudad con ese nombre en el país seleccionado.',
      }),
    });

    await expect(
      guardarCiudad({ id: 'BOG', nombre: 'Bogotá', idPais: 'COL' }, false),
    ).rejects.toThrow(
      'Ya existe una ciudad con ese nombre en el país seleccionado.',
    );
  });
});

describe('eliminarCiudad', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarCiudad('BOG')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/ciudades/BOG', {
      method: 'DELETE',
    });
  });

  it('propaga el mensaje cuando la ciudad tiene sedes asociadas', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'No se puede eliminar la ciudad porque tiene sedes asociadas.',
      }),
    });

    await expect(eliminarCiudad('HAB')).rejects.toThrow(
      'No se puede eliminar la ciudad porque tiene sedes asociadas.',
    );
  });
});
