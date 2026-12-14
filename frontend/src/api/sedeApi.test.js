import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  consultarExistenciaSede,
  consultarUnicidadSede,
  eliminarSede,
  guardarSede,
  obtenerSede,
  obtenerSedes,
  obtenerTodasLasSedes,
} from './sedeApi';

describe('obtenerSedes', () => {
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

    await obtenerSedes({ page: 2, size: 10, busqueda: 'Estadio' });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/sedes?page=2&size=10&busqueda=Estadio',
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

    await obtenerSedes({ page: 0, size: 10, busqueda: '   ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/sedes?page=0&size=10');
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

    await obtenerSedes();

    expect(fetch.mock.calls[0][0]).toBe('/api/sedes?page=0&size=10');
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

    await obtenerSedes({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/sedes?page=0&size=10', {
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

    await expect(obtenerSedes({ page: -1 })).rejects.toThrow(
      'Los parámetros de paginación no son válidos.',
    );
  });
});

describe('obtenerTodasLasSedes', () => {
  const estadio = {
    id: 'EST',
    nombre: 'Estadio El Campín',
    idCiudad: 'BOG',
    nombreCiudad: 'Bogotá',
    nombrePais: 'Colombia',
  };
  const coliseo = {
    id: 'COL',
    nombre: 'Coliseo El Pueblo',
    idCiudad: 'CALI',
    nombreCiudad: 'Cali',
    nombrePais: 'Colombia',
  };
  const atanasio = {
    id: 'ATN',
    nombre: 'Atanasio Girardot',
    idCiudad: 'MED',
    nombreCiudad: 'Medellín',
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
        content: [estadio, coliseo],
        totalPages: 1,
      }),
    });

    await expect(obtenerTodasLasSedes()).resolves.toEqual([estadio, coliseo]);
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe('/api/sedes?page=0&size=100');
  });

  it('concatena todas las páginas del catálogo', async () => {
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [estadio], totalPages: 3 }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [coliseo], totalPages: 3 }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [atanasio], totalPages: 3 }),
      });

    await expect(obtenerTodasLasSedes()).resolves.toEqual([
      estadio,
      coliseo,
      atanasio,
    ]);
    expect(fetch.mock.calls.map(([url]) => url)).toEqual([
      '/api/sedes?page=0&size=100',
      '/api/sedes?page=1&size=100',
      '/api/sedes?page=2&size=100',
    ]);
  });

  it('propaga el error de una página posterior', async () => {
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ content: [estadio], totalPages: 2 }),
      })
      .mockRejectedValueOnce(new Error('Failed to fetch'));

    await expect(obtenerTodasLasSedes()).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('obtenerSede', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la sede por su ID', async () => {
    const sede = {
      id: 'EST',
      nombre: 'Estadio',
      idCiudad: 'BOG',
      nombreCiudad: 'Bogotá',
      nombrePais: 'Colombia',
    };
    fetch.mockResolvedValue({ ok: true, json: async () => sede });

    await expect(obtenerSede('EST')).resolves.toEqual(sede);
    expect(fetch).toHaveBeenCalledWith('/api/sedes/EST');
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({ mensaje: 'No existe una sede con el ID ZZZ.' }),
    });

    await expect(obtenerSede('ZZZ')).rejects.toThrow(
      'No existe una sede con el ID ZZZ.',
    );
  });
});

describe('consultarExistenciaSede', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('devuelve true cuando el servidor responde 200', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200 });

    await expect(consultarExistenciaSede('EST')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/sedes/EST');
  });

  it('devuelve false cuando el servidor responde 404', async () => {
    fetch.mockResolvedValue({ ok: false, status: 404 });

    await expect(consultarExistenciaSede('EST')).resolves.toBe(false);
  });

  it('propaga el mensaje del servidor ante otros errores', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    });

    await expect(consultarExistenciaSede('EST')).rejects.toThrow(
      'Ocurrió un error en el servidor.',
    );
  });

  it('rechaza cuando falla la red', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(consultarExistenciaSede('EST')).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('consultarUnicidadSede', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la unicidad con nombre y ciudad', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: true }) });

    await expect(
      consultarUnicidadSede({ nombre: 'Estadio', idCiudad: 'BOG' }),
    ).resolves.toEqual({ existe: true });
    expect(fetch).toHaveBeenCalledWith(
      '/api/sedes/unicidad?nombre=Estadio&idCiudad=BOG',
    );
  });

  it('incluye idExcluir cuando está presente', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: false }) });

    await consultarUnicidadSede({
      nombre: 'Estadio',
      idCiudad: 'BOG',
      idExcluir: 'EST',
    });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/sedes/unicidad?nombre=Estadio&idCiudad=BOG&idExcluir=EST',
    );
  });

  it('omite idExcluir cuando está vacío', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ existe: false }) });

    await consultarUnicidadSede({
      nombre: 'Estadio',
      idCiudad: 'BOG',
      idExcluir: '   ',
    });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/sedes/unicidad?nombre=Estadio&idCiudad=BOG',
    );
  });

  it('propaga el mensaje de validación del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ mensaje: 'La ciudad indicada no existe.' }),
    });

    await expect(
      consultarUnicidadSede({ nombre: 'Estadio', idCiudad: 'ZZZ' }),
    ).rejects.toThrow('La ciudad indicada no existe.');
  });
});

describe('guardarSede', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear una sede', async () => {
    const sede = { id: 'EST', nombre: 'Estadio', idCiudad: 'BOG' };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...sede, nombreCiudad: 'Bogotá', nombrePais: 'Colombia' }),
    });

    await expect(guardarSede(sede, false)).resolves.toEqual({
      ...sede,
      nombreCiudad: 'Bogotá',
      nombrePais: 'Colombia',
    });
    expect(fetch).toHaveBeenCalledWith(
      '/api/sedes',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(sede),
      }),
    );
  });

  it('usa PUT con el ID en la URL al editar', async () => {
    const sede = { id: 'EST', nombre: 'Estadio Nuevo', idCiudad: 'MED' };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...sede, nombreCiudad: 'Medellín', nombrePais: 'Colombia' }),
    });

    await guardarSede(sede, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/sedes/EST',
      expect.objectContaining({ method: 'PUT' }),
    );
  });

  it('propaga el mensaje del servidor al rechazar el alta', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'Ya existe una sede con ese nombre en la ciudad seleccionada.',
      }),
    });

    await expect(
      guardarSede({ id: 'EST', nombre: 'Estadio', idCiudad: 'BOG' }, false),
    ).rejects.toThrow(
      'Ya existe una sede con ese nombre en la ciudad seleccionada.',
    );
  });
});

describe('eliminarSede', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarSede('EST')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/sedes/EST', {
      method: 'DELETE',
    });
  });

  it('propaga el mensaje cuando la sede tiene competencias asociadas', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'No se puede eliminar la sede porque tiene competencias asociadas.',
      }),
    });

    await expect(eliminarSede('EST')).rejects.toThrow(
      'No se puede eliminar la sede porque tiene competencias asociadas.',
    );
  });
});
