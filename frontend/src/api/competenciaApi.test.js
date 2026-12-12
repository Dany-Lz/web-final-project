import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  MENSAJE_RED,
  cambiarEstadoCompetencia,
  eliminarCompetencia,
  guardarCompetencia,
  obtenerCompetencia,
  obtenerCompetencias,
  obtenerCompetenciasProgramadas,
} from './competenciaApi';

const competencia = {
  id: 'C001',
  nombre: 'Maratón de Bogotá',
  estado: 'Programada',
  fechaInicio: '2026-08-15',
  fechaFin: '2026-08-15',
  idSede: 'EST',
  nombreSede: 'Estadio El Campín',
  idCiudad: 'BOG',
  nombreCiudad: 'Bogotá',
  inscripcionesAsociadas: 3,
};

describe('obtenerCompetencias', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('construye la query con page, size, busqueda y estado', async () => {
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

    await obtenerCompetencias({
      page: 2,
      size: 10,
      busqueda: 'Maratón',
      estado: 'Programada',
    });

    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/competencias?page=2&size=10&busqueda=Marat%C3%B3n&estado=Programada',
    );
  });

  it('omite busqueda y estado cuando están vacíos o solo tienen espacios', async () => {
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

    await obtenerCompetencias({ page: 0, size: 10, busqueda: '   ', estado: '  ' });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/competencias?page=0&size=10',
    );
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

    await obtenerCompetencias();

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/competencias?page=0&size=10',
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

    await obtenerCompetencias({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/competencias?page=0&size=10', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      json: async () => ({
        mensaje: 'El estado indicado no es válido.',
      }),
    });

    await expect(obtenerCompetencias({ estado: 'Cancelada' })).rejects.toThrow(
      'El estado indicado no es válido.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerCompetencias()).rejects.toThrow(MENSAJE_RED);
  });

  it('reenvía AbortError sin traducirlo', async () => {
    const abortError = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abortError);

    await expect(obtenerCompetencias()).rejects.toBe(abortError);
  });
});

describe('obtenerCompetencia', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta la competencia por su ID', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => competencia });

    await expect(obtenerCompetencia('C001')).resolves.toEqual(competencia);
    expect(fetch).toHaveBeenCalledWith('/api/competencias/C001');
  });

  it('propaga el mensaje del servidor cuando no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje: 'No existe una competencia con el ID C999.',
      }),
    });

    await expect(obtenerCompetencia('C999')).rejects.toThrow(
      'No existe una competencia con el ID C999.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerCompetencia('C001')).rejects.toThrow(MENSAJE_RED);
  });
});

describe('guardarCompetencia', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('usa POST al crear una competencia', async () => {
    const datos = {
      nombre: 'Maratón de Bogotá',
      fechaInicio: '2026-08-15',
      fechaFin: '2026-08-15',
      idSede: 'EST',
    };
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({ ...datos, id: 'C007', estado: 'Programada' }),
    });

    await expect(guardarCompetencia(datos, false)).resolves.toEqual({
      ...datos,
      id: 'C007',
      estado: 'Programada',
    });
    expect(fetch).toHaveBeenCalledWith(
      '/api/competencias',
      expect.objectContaining({
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(datos),
      }),
    );
  });

  it('usa PUT con el ID en la URL al editar', async () => {
    const datos = {
      ...competencia,
      nombre: 'Maratón de Bogotá 2026',
    };
    fetch.mockResolvedValue({ ok: true, json: async () => datos });

    await guardarCompetencia(datos, true);

    expect(fetch).toHaveBeenCalledWith(
      '/api/competencias/C001',
      expect.objectContaining({
        method: 'PUT',
        body: JSON.stringify(datos),
      }),
    );
  });

  it('rechaza una edición sin ID y no llama al servidor', async () => {
    await expect(
      guardarCompetencia({ nombre: 'Maratón de Bogotá' }, true),
    ).rejects.toThrow('No se puede actualizar la competencia: falta el ID.');

    expect(fetch).not.toHaveBeenCalled();
  });

  it('propaga el mensaje de validación del servidor', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
      }),
    });

    await expect(
      guardarCompetencia(
        {
          nombre: 'Maratón',
          fechaInicio: '2026-08-15',
          fechaFin: '2026-08-14',
          idSede: 'EST',
        },
        false,
      ),
    ).rejects.toThrow(
      'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(
      guardarCompetencia(
        {
          nombre: 'Maratón',
          fechaInicio: '2026-08-15',
          fechaFin: '2026-08-15',
          idSede: 'EST',
        },
        false,
      ),
    ).rejects.toThrow(MENSAJE_RED);
  });
});

describe('cambiarEstadoCompetencia', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía PUT con el nuevo estado y devuelve el recurso actualizado', async () => {
    const actualizada = { ...competencia, estado: 'En curso' };
    fetch.mockResolvedValue({ ok: true, json: async () => actualizada });

    await expect(cambiarEstadoCompetencia('C001', 'En curso')).resolves.toEqual(
      actualizada,
    );
    expect(fetch).toHaveBeenCalledWith(
      '/api/competencias/C001/estado',
      expect.objectContaining({
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ estado: 'En curso' }),
      }),
    );
  });

  it('propaga el mensaje de transición no permitida', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'La transición de estado solicitada no está permitida.',
      }),
    });

    await expect(cambiarEstadoCompetencia('C001', 'Finalizada')).rejects.toThrow(
      'La transición de estado solicitada no está permitida.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(cambiarEstadoCompetencia('C001', 'En curso')).rejects.toThrow(
      MENSAJE_RED,
    );
  });
});

describe('eliminarCompetencia', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('envía DELETE y devuelve true cuando el borrado es exitoso', async () => {
    fetch.mockResolvedValue({ ok: true, status: 204 });

    await expect(eliminarCompetencia('C001')).resolves.toBe(true);
    expect(fetch).toHaveBeenCalledWith('/api/competencias/C001', {
      method: 'DELETE',
    });
  });

  it('propaga el mensaje cuando la competencia tiene inscripciones', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje:
          'No se puede eliminar la competencia porque tiene inscripciones registradas.',
      }),
    });

    await expect(eliminarCompetencia('C001')).rejects.toThrow(
      'No se puede eliminar la competencia porque tiene inscripciones registradas.',
    );
  });

  it('propaga el mensaje cuando la competencia no existe', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 404,
      json: async () => ({
        mensaje: 'No existe una competencia con el ID C999.',
      }),
    });

    await expect(eliminarCompetencia('C999')).rejects.toThrow(
      'No existe una competencia con el ID C999.',
    );
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(eliminarCompetencia('C001')).rejects.toThrow(MENSAJE_RED);
  });
});

describe('obtenerCompetenciasProgramadas', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('devuelve las competencias de una sola página', async () => {
    fetch.mockResolvedValue({
      ok: true,
      json: async () => ({
        content: [competencia],
        page: 0,
        size: 100,
        totalElements: 1,
        totalPages: 1,
      }),
    });

    await expect(obtenerCompetenciasProgramadas()).resolves.toEqual([
      competencia,
    ]);
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/competencias?page=0&size=100&estado=Programada',
    );
  });

  it('recorre todas las páginas y concatena los resultados', async () => {
    const segunda = { ...competencia, id: 'C002' };
    fetch
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          content: [competencia],
          page: 0,
          size: 100,
          totalElements: 2,
          totalPages: 2,
        }),
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          content: [segunda],
          page: 1,
          size: 100,
          totalElements: 2,
          totalPages: 2,
        }),
      });

    await expect(obtenerCompetenciasProgramadas()).resolves.toEqual([
      competencia,
      segunda,
    ]);
    expect(fetch.mock.calls[0][0]).toBe(
      '/api/competencias?page=0&size=100&estado=Programada',
    );
    expect(fetch.mock.calls[1][0]).toBe(
      '/api/competencias?page=1&size=100&estado=Programada',
    );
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

    await obtenerCompetenciasProgramadas({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith(
      '/api/competencias?page=0&size=100&estado=Programada',
      { signal: controller.signal },
    );
  });

  it('propaga el mensaje de error del backend', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({
        mensaje: 'Los filtros indicados no son válidos.',
      }),
    });

    await expect(obtenerCompetenciasProgramadas()).rejects.toThrow(
      'Los filtros indicados no son válidos.',
    );
  });
});
