import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  MENSAJE_RED,
  eliminarInscripcion,
  guardarInscripcion,
  obtenerInscripcion,
  obtenerInscripciones,
} from './inscripcionApi';

const inscripcion = {
  idAtleta: '95051200123',
  idComp: 'C003',
  fechaInicioInsc: '2026-10-05',
  fechaFinReal: null,
  resultado: 'Participante',
  cantMedallas: 0,
  ciEntrenador: null,
};

describe('obtenerInscripciones', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('construye la query con page, size y todos los filtros', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [],
        page: 2,
        size: 5,
        totalElements: 0,
        totalPages: 0,
      }),
    });

    await obtenerInscripciones({
      page: 2,
      size: 5,
      busqueda: 'Pérez',
      idComp: 'C003',
      estadoComp: 'Programada',
      resultado: 'Ganador',
      completada: 'true',
    });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/inscripciones?page=2&size=5&busqueda=P%C3%A9rez&idComp=C003&estadoComp=Programada&resultado=Ganador&completada=true',
    );
  });

  it('omite los filtros vacíos o con solo espacios', async () => {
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

    await obtenerInscripciones({
      busqueda: '   ',
      idComp: ' ',
      estadoComp: '',
      resultado: '  ',
      completada: '',
    });

    expect(fetch.mock.calls[0][0]).toBe('/api/inscripciones?page=0&size=10');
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

    await obtenerInscripciones();

    expect(fetch.mock.calls[0][0]).toBe('/api/inscripciones?page=0&size=10');
  });

  it('envía completada=false cuando el filtro es booleano falso', async () => {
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

    await obtenerInscripciones({ completada: false });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/inscripciones?page=0&size=10&completada=false',
    );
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

    await obtenerInscripciones({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/inscripciones?page=0&size=10', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje de error del backend con su estado', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'Los filtros indicados no son válidos.',
      }),
    });

    await expect(
      obtenerInscripciones({ estadoComp: 'Cancelada' }),
    ).rejects.toMatchObject({
      message: 'Los filtros indicados no son válidos.',
      status: 400,
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerInscripciones()).rejects.toThrow(MENSAJE_RED);
  });

  it('reenvía AbortError sin traducirlo', async () => {
    const abortError = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abortError);

    await expect(obtenerInscripciones()).rejects.toBe(abortError);
  });
});

describe('obtenerInscripcion', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la inscripción por atleta y competencia', async () => {
    const detalle = { ...inscripcion, marcasAsociadas: 2 };
    fetch.mockResolvedValue({ ok: true, json: async () => detalle });

    await expect(obtenerInscripcion('95051200123', 'C003')).resolves.toEqual(
      detalle,
    );
    expect(fetch).toHaveBeenCalledWith(
      '/api/inscripciones/95051200123/C003',
    );
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje:
          'No existe una inscripción para el atleta indicado en la competencia indicada.',
      }),
    });

    await expect(obtenerInscripcion('95051200123', 'C999')).rejects.toMatchObject({
      status: 404,
      message:
        'No existe una inscripción para el atleta indicado en la competencia indicada.',
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerInscripcion('95051200123', 'C003')).rejects.toThrow(
      MENSAJE_RED,
    );
  });
});

describe('guardarInscripcion', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear una inscripción', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => inscripcion });

    await expect(guardarInscripcion(inscripcion, false)).resolves.toEqual(
      inscripcion,
    );
    expect(fetch).toHaveBeenCalledWith(
      '/api/inscripciones',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(inscripcion),
      }),
    );
  });

  it('usa PUT con atleta y competencia en la URL al editar', async () => {
    const datos = { ...inscripcion, cantMedallas: 2, resultado: 'Ganador' };
    fetch.mockResolvedValue({ ok: true, json: async () => datos });

    await guardarInscripcion(datos, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/inscripciones/95051200123/C003',
      expect.objectContaining({
        method: 'PUT',
        body: JSON.stringify(datos),
      }),
    );
  });

  it('rechaza una edición sin identidad y no llama al servidor', async () => {
    await expect(
      guardarInscripcion({ fechaInicioInsc: '2026-10-05' }, true),
    ).rejects.toThrow(
      'No se puede actualizar la inscripción: faltan el atleta y la competencia.',
    );

    expect(fetch).not.toHaveBeenCalled();
  });

  it('propaga el mensaje de validación del servidor', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje:
          'Solo se pueden inscribir atletas en competencias en estado "Programada".',
      }),
    });

    await expect(guardarInscripcion(inscripcion, false)).rejects.toThrow(
      'Solo se pueden inscribir atletas en competencias en estado "Programada".',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(guardarInscripcion(inscripcion, false)).rejects.toThrow(
      MENSAJE_RED,
    );
  });
});

describe('eliminarInscripcion', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarInscripcion('95051200123', 'C003')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith(
      '/api/inscripciones/95051200123/C003',
      { method: 'DELETE' },
    );
  });

  it('propaga el mensaje cuando la inscripción no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje:
          'No existe una inscripción para el atleta indicado en la competencia indicada.',
      }),
    });

    await expect(eliminarInscripcion('95051200123', 'C003')).rejects.toMatchObject(
      {
        status: 404,
        message:
          'No existe una inscripción para el atleta indicado en la competencia indicada.',
      },
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(eliminarInscripcion('95051200123', 'C003')).rejects.toThrow(
      MENSAJE_RED,
    );
  });
});
