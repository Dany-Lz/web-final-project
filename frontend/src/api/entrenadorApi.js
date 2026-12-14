import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/entrenadores`;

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

// Función auxiliar para extraer el mensaje de error del backend
const manejarRespuesta = async (res) => {
  if (!res.ok) {
    let mensajeError = 'Ocurrió un error inesperado en el servidor.';
    try {
      // Intentamos leer el JSON del backend
      const errorData = await res.json();
      mensajeError = errorData.mensaje || errorData.message || mensajeError;
    } catch {
      // Si no es JSON, leemos el texto plano
      try {
        const texto = await res.text();
        mensajeError = texto.substring(0, 100);
      } catch {
        // Si todo falla, dejamos el mensaje por defecto
      }
    }
    throw new Error(mensajeError);
  }
  return res;
};

export const obtenerEntrenadores = async ({
  page = 0,
  size = 10,
  busqueda = '',
  signal,
} = {}) => {
  const params = new URLSearchParams();
  params.set('page', String(page));
  params.set('size', String(size));

  const termino = (busqueda ?? '').trim();
  if (termino) {
    params.set('busqueda', termino);
  }

  const res = await solicitar(`${API_URL}?${params.toString()}`, { signal });
  await manejarRespuesta(res);
  return res.json();
};

export const obtenerEntrenador = async (ci) => {
  const res = await solicitar(`${API_URL}/${ci}`);
  await manejarRespuesta(res);
  return res.json();
};

export const consultarExistenciaEntrenador = async (ci) => {
  const res = await solicitar(`${API_URL}/${ci}`);

  // 404 significa que el CI está disponible para el alta.
  if (res.status === 404) return false;

  // Cualquier otro error se propaga con el mensaje del servidor.
  await manejarRespuesta(res);
  return true;
};

export const guardarEntrenador = async (entrenador, esEdicion) => {
  const url = esEdicion ? `${API_URL}/${entrenador.ci}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(entrenador),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarEntrenador = async (ci) => {
  const res = await solicitar(`${API_URL}/${ci}`, { method: 'DELETE' });
  await manejarRespuesta(res);
  return true;
};

export const obtenerTodosLosEntrenadores = async ({ signal } = {}) => {
  const entrenadores = [];
  let page = 0;
  let totalPages = 1;

  while (page < totalPages) {
    const datos = await obtenerEntrenadores({ page, size: 100, signal });
    entrenadores.push(...(datos?.content ?? []));
    totalPages = Number(datos?.totalPages ?? 0);
    page += 1;
  }

  return entrenadores;
};
