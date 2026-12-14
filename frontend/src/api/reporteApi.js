import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/reportes`;

export const MENSAJE_RED = 'No se pudo conectar con el servidor.';

const solicitar = async (url, opciones) => {
  try {
    return await fetchAutenticado(url, opciones ?? {}, { lanzarError: false });
  } catch (error) {
    if (error?.name === 'AbortError' || error?.status === 401 || error?.status === 403) {
      throw error;
    }
    throw new Error(MENSAJE_RED, { cause: error });
  }
};

const manejarRespuesta = async (res) => {
  if (!res.ok) {
    let mensajeError = 'Ocurrió un error inesperado en el servidor.';
    try {
      const errorData = await res.json();
      mensajeError = errorData.mensaje || errorData.message || mensajeError;
    } catch {
      try {
        const texto = await res.text();
        mensajeError = texto.substring(0, 100);
      } catch {
        // Si todo falla, dejamos el mensaje por defecto
      }
    }
    throw Object.assign(new Error(mensajeError), { status: res.status });
  }
  return res;
};

const textoOpcional = (valor) => {
  if (valor === null || valor === undefined) return '';
  return String(valor).trim();
};

const consultar = async (ruta, signal) => {
  const url = `${API_URL}${ruta}`;
  const res = signal === undefined
    ? await solicitar(url)
    : await solicitar(url, { signal });
  await manejarRespuesta(res);
  return res.json();
};

const construirRuta = (nombre, parametros) => {
  const params = new URLSearchParams();
  Object.entries(parametros).forEach(([clave, valor]) => {
    const texto = textoOpcional(valor);
    if (texto) {
      params.set(clave, texto);
    }
  });
  const query = params.toString();
  return `/${nombre}${query ? `?${query}` : ''}`;
};

export const obtenerMedallero = async ({ idComp = '', signal } = {}) => {
  return consultar(construirRuta('medallero', { idComp }), signal);
};

export const obtenerPodio = async ({ idComp = '', signal } = {}) => {
  return consultar(construirRuta('podio', { idComp }), signal);
};

export const obtenerProgresion = async ({ idAtleta = '', idTipoPrueba = '', signal } = {}) => {
  return consultar(construirRuta('progresion', { idAtleta, idTipoPrueba }), signal);
};

export const obtenerCompetenciasElegibles = async ({ signal } = {}) => {
  return consultar('/competencias', signal);
};
