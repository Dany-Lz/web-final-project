import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  MENSAJE_RED,
  eliminarMarca,
  guardarMarca,
  obtenerMarca,
  obtenerMarcas,
} from './marcaApi';

const marca = {
  idMarca: 'M002',
  idAtleta: '95051200123',
  idComp: 'C004',
  idTipoPrueba: 1,
  valorMarca: 9.92,
  puesto: 1,
  fechaRegMarca: '2024-06-04',
};

const pagina = {
  content: [marca],
  page: 0,
  size: 10,
  totalElements: 1,
  totalPages: 1,
};

describe('obtenerMarcas', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('construye la query con page, size, búsqueda y filtro', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => pagina });

    await obtenerMarcas({
      page: 1,
      size: 20,
      busqueda: 'Pérez',
      idTipoPrueba: 2,
    });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/marcas?page=1&size=20&busqueda=P%C3%A9rez&idTipoPrueba=2',
    );
  });

  it('usa page 0 y size 10 por defecto', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => pagina });

    await obtenerMarcas();

    expect(fetch.mock.calls[0][0]).toBe('/api/marcas?page=0&size=10');
  });

  it('omite los filtros vacíos o con solo espacios', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => pagina });

    await obtenerMarcas({ busqueda: '   ', idTipoPrueba: '  ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/marcas?page=0&size=10');
  });

  it('reenvía la señal de cancelación', async () => {
    const controller = new AbortController();
    fetch.mockResolvedValue({ ok: true, json: async () => pagina });

    await obtenerMarcas({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/marcas?page=0&size=10', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje del backend con su estado', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'El filtro de tipo de prueba no es válido.',
      }),
    });

    await expect(obtenerMarcas({ idTipoPrueba: 99 })).rejects.toMatchObject({
      message: 'El filtro de tipo de prueba no es válido.',
      status: 400,
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerMarcas()).rejects.toThrow(MENSAJE_RED);
  });

  it('reenvía AbortError sin traducirlo', async () => {
    const abortError = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abortError);

    await expect(obtenerMarcas()).rejects.toBe(abortError);
  });
});

describe('obtenerMarca', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la marca por su ID', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => marca });

    await expect(obtenerMarca(' M002 ')).resolves.toEqual(marca);
    expect(fetch).toHaveBeenCalledWith('/api/marcas/M002');
  });

  it('propaga el 404 con el mensaje del servidor', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({ mensaje: 'No existe una marca con el ID M999.' }),
    });

    await expect(obtenerMarca('M999')).rejects.toMatchObject({
      status: 404,
      message: 'No existe una marca con el ID M999.',
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerMarca('M002')).rejects.toThrow(MENSAJE_RED);
  });
});

describe('guardarMarca', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear una marca', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => marca });

    await expect(guardarMarca(marca, false)).resolves.toEqual(marca);
    expect(fetch).toHaveBeenCalledWith(
      '/api/marcas',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(marca),
      }),
    );
  });

  it('usa PUT con el ID de la ruta al editar', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => marca });

    await guardarMarca({ ...marca, idMarca: ' M002 ' }, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/marcas/M002',
      expect.objectContaining({
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
      }),
    );
  });

  it('rechaza una edición sin ID y no llama al servidor', async () => {
    await expect(guardarMarca({ valorMarca: 9.92 }, true)).rejects.toThrow(
      'No se puede actualizar la marca: falta el ID.',
    );

    expect(fetch).not.toHaveBeenCalled();
  });

  it('propaga el mensaje de validación del servidor', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje:
          'Ya existe una marca de este tipo de prueba para la inscripción indicada.',
      }),
    });

    await expect(guardarMarca(marca, false)).rejects.toMatchObject({
      status: 400,
      message:
        'Ya existe una marca de este tipo de prueba para la inscripción indicada.',
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(guardarMarca(marca, false)).rejects.toThrow(MENSAJE_RED);
  });
});

describe('eliminarMarca', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarMarca(' M002 ')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/marcas/M002', {
      method: 'DELETE',
    });
  });

  it('propaga el 404 cuando la marca no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({ mensaje: 'No existe una marca con el ID M999.' }),
    });

    await expect(eliminarMarca('M999')).rejects.toMatchObject({
      status: 404,
      message: 'No existe una marca con el ID M999.',
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(eliminarMarca('M002')).rejects.toThrow(MENSAJE_RED);
  });
});
