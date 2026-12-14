import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/competencias`;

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

export const obtenerCompetencias = async ({
  page = 0,
  size = 10,
  busqueda = '',
  estado = '',
  signal,
} = {}) => {
  const params = new URLSearchParams();
  params.set('page', String(page));
  params.set('size', String(size));

  const termino = (busqueda ?? '').trim();
  if (termino) {
    params.set('busqueda', termino);
  }

  const estadoFiltro = (estado ?? '').trim();
  if (estadoFiltro) {
    params.set('estado', estadoFiltro);
  }

  const res = await solicitar(`${API_URL}?${params.toString()}`, { signal });
  await manejarRespuesta(res);
  return res.json();
};

export const obtenerCompetencia = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);
  await manejarRespuesta(res);
  return res.json();
};

export const guardarCompetencia = async (competencia, esEdicion) => {
  const id = competencia?.id == null ? '' : String(competencia.id).trim();
  if (esEdicion && !id) {
    throw new Error('No se puede actualizar la competencia: falta el ID.');
  }

  const url = esEdicion ? `${API_URL}/${id}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(competencia),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const cambiarEstadoCompetencia = async (id, estado) => {
  const res = await solicitar(`${API_URL}/${id}/estado`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ estado }),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarCompetencia = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`, { method: 'DELETE' });
  await manejarRespuesta(res);
  return true;
};

export const obtenerTodasLasCompetencias = async ({
  estado = '',
  signal,
} = {}) => {
  const competencias = [];
  let page = 0;
  let totalPages = 1;

  while (page < totalPages) {
    const datos = await obtenerCompetencias({
      page,
      size: 100,
      estado,
      signal,
    });
    competencias.push(...(datos?.content ?? []));
    totalPages = Number(datos?.totalPages ?? 0);
    page += 1;
  }

  return competencias;
};

export const obtenerCompetenciasProgramadas = ({ signal } = {}) =>
  obtenerTodasLasCompetencias({ estado: 'Programada', signal });
