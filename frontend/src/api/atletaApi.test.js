import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  consultarExistenciaAtleta,
  guardarAtleta,
  obtenerAtletas,
} from './atletaApi';

describe('obtenerAtletas', () => {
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
      json: async () => ({ content: [], page: 2, size: 10, totalElements: 0, totalPages: 0 }),
    });

    await obtenerAtletas({ page: 2, size: 10, busqueda: 'José' });

    expect(fetch).toHaveBeenCalledTimes(1);
    const url = fetch.mock.calls[0][0];
    expect(url).toBe('/api/atletas?page=2&size=10&busqueda=Jos%C3%A9');
  });

  it('omite busqueda cuando está vacía o solo tiene espacios', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }),
    });

    await obtenerAtletas({ page: 0, size: 10, busqueda: '   ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/atletas?page=0&size=10');
  });

  it('usa page 0 y size 10 por defecto', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 }),
    });

    await obtenerAtletas();

    expect(fetch.mock.calls[0][0]).toBe('/api/atletas?page=0&size=10');
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      json: async () => ({ mensaje: 'El número de página no puede ser negativo.' }),
    });

    await expect(obtenerAtletas({ page: -1 })).rejects.toThrow(
      'El número de página no puede ser negativo.',
    );
  });
});

describe('consultarExistenciaAtleta', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el atleta por su ID y devuelve true con 200', async () => {
    fetch.mockResolvedValue({ ok: true, status: 200 });

    const existe = await consultarExistenciaAtleta('98010112345');

    expect(existe).toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/atletas/98010112345');
  });

  it('devuelve false cuando el servidor responde 404', async () => {
    fetch.mockResolvedValue({ ok: false, status: 404 });

    await expect(consultarExistenciaAtleta('98010112345')).resolves.toBe(false);
  });

  it('propaga el mensaje del servidor ante otros errores', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({ mensaje: 'Ocurrió un error en el servidor.' }),
    });

    await expect(consultarExistenciaAtleta('98010112345')).rejects.toThrow(
      'Ocurrió un error en el servidor.',
    );
  });

  it('rechaza cuando falla la red', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(consultarExistenciaAtleta('98010112345')).rejects.toThrow(
      'No se pudo conectar con el servidor.',
    );
  });
});

describe('guardarAtleta', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('propaga el mensaje del servidor al guardar', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ mensaje: 'Ya existe un atleta con el ID 98010112345.' }),
    });

    await expect(
      guardarAtleta({ numId: '98010112345' }, false),
    ).rejects.toThrow('Ya existe un atleta con el ID 98010112345.');
  });

  it('usa el ID del atleta en la URL al editar', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ numId: '98010112345' }) });

    await guardarAtleta({ numId: '98010112345' }, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/atletas/98010112345',
      expect.objectContaining({ method: 'PUT' }),
    );
  });
});
