import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  MENSAJE_RED,
  obtenerCompetenciasElegibles,
  obtenerMedallero,
  obtenerPodio,
  obtenerProgresion,
} from './reporteApi';

describe('reporteApi', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el medallero sin filtro cuando no se indica competencia', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await expect(obtenerMedallero()).resolves.toEqual([]);
    expect(fetch).toHaveBeenCalledWith('/api/reportes/medallero');
  });

  it('recorta el idComp y lo envía como query', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await obtenerMedallero({ idComp: ' C004 ' });

    expect(fetch.mock.calls[0][0]).toBe('/api/reportes/medallero?idComp=C004');
  });

  it('omite el idComp vacío o con solo espacios', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await obtenerMedallero({ idComp: '   ' });
    await obtenerPodio({ idComp: '' });

    expect(fetch.mock.calls[0][0]).toBe('/api/reportes/medallero');
    expect(fetch.mock.calls[1][0]).toBe('/api/reportes/podio');
  });

  it('consulta el podio con la competencia indicada', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await obtenerPodio({ idComp: 'C004' });

    expect(fetch.mock.calls[0][0]).toBe('/api/reportes/podio?idComp=C004');
  });

  it('consulta la progresión con atleta y tipo de prueba', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => ({ marcas: [] }) });

    await obtenerProgresion({ idAtleta: ' 95051200123 ', idTipoPrueba: 1 });

    expect(fetch.mock.calls[0][0]).toBe(
      '/api/reportes/progresion?idAtleta=95051200123&idTipoPrueba=1',
    );
  });

  it('consulta las competencias elegibles', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await expect(obtenerCompetenciasElegibles()).resolves.toEqual([]);
    expect(fetch).toHaveBeenCalledWith('/api/reportes/competencias');
  });

  it('reenvía la señal de cancelación', async () => {
    const controller = new AbortController();
    fetch.mockResolvedValue({ ok: true, json: async () => [] });

    await obtenerMedallero({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/reportes/medallero', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje del backend con su estado', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 400,
      json: async () => ({ mensaje: 'La competencia indicada no existe.' }),
    });

    await expect(obtenerPodio({ idComp: 'C999' })).rejects.toMatchObject({
      message: 'La competencia indicada no existe.',
      status: 400,
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerMedallero()).rejects.toThrow(MENSAJE_RED);
  });

  it('reenvía AbortError sin traducirlo', async () => {
    const abortError = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abortError);

    await expect(obtenerMedallero()).rejects.toBe(abortError);
  });
});
