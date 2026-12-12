import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { MENSAJE_RED, obtenerTiposPrueba } from './tipoPruebaApi';

const tipos = [
  { idTipoPrueba: 1, nombre: '100m planos', unidadMedida: 'segundos' },
  { idTipoPrueba: 2, nombre: 'Salto largo', unidadMedida: 'metros' },
];

describe('obtenerTiposPrueba', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn());
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
  });

  it('consulta el nomenclador de tipos de prueba', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => tipos });

    await expect(obtenerTiposPrueba()).resolves.toEqual(tipos);
    expect(fetch).toHaveBeenCalledWith('/api/tipos-prueba');
  });

  it('reenvía la señal de cancelación', async () => {
    const controller = new AbortController();
    fetch.mockResolvedValue({ ok: true, json: async () => tipos });

    await obtenerTiposPrueba({ signal: controller.signal });

    expect(fetch).toHaveBeenCalledWith('/api/tipos-prueba', {
      signal: controller.signal,
    });
  });

  it('propaga el mensaje del backend con su estado', async () => {
    fetch.mockResolvedValue({
      ok: false,
      status: 500,
      json: async () => ({
        mensaje: 'Ocurrió un error inesperado en el servidor.',
      }),
    });

    await expect(obtenerTiposPrueba()).rejects.toMatchObject({
      status: 500,
      message: 'Ocurrió un error inesperado en el servidor.',
    });
  });

  it('traduce el fallo de red a un mensaje en español', async () => {
    fetch.mockRejectedValue(new TypeError('Failed to fetch'));

    await expect(obtenerTiposPrueba()).rejects.toThrow(MENSAJE_RED);
  });

  it('reenvía AbortError sin traducirlo', async () => {
    const abortError = new DOMException('Aborted', 'AbortError');
    fetch.mockRejectedValue(abortError);

    await expect(obtenerTiposPrueba()).rejects.toBe(abortError);
  });
});
