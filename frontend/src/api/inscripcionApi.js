import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/inscripciones`;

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

export const obtenerInscripciones = async ({
  page = 0,
  size = 10,
  busqueda = '',
  idComp = '',
  estadoComp = '',
  resultado = '',
  completada = '',
  signal,
} = {}) => {
  const params = new URLSearchParams();
  params.set('page', String(page));
  params.set('size', String(size));

  const termino = textoOpcional(busqueda);
  if (termino) {
    params.set('busqueda', termino);
  }

  const competencia = textoOpcional(idComp);
  if (competencia) {
    params.set('idComp', competencia);
  }

  const estado = textoOpcional(estadoComp);
  if (estado) {
    params.set('estadoComp', estado);
  }

  const resultadoFiltro = textoOpcional(resultado);
  if (resultadoFiltro) {
    params.set('resultado', resultadoFiltro);
  }

  const completadaFiltro = textoOpcional(completada);
  if (completadaFiltro) {
    params.set('completada', completadaFiltro);
  }

  const res = await solicitar(`${API_URL}?${params.toString()}`, { signal });
  await manejarRespuesta(res);
  return res.json();
};

export const obtenerInscripcion = async (idAtleta, idComp) => {
  const res = await solicitar(
    `${API_URL}/${textoOpcional(idAtleta)}/${textoOpcional(idComp)}`,
  );
  await manejarRespuesta(res);
  return res.json();
};

export const guardarInscripcion = async (inscripcion, esEdicion) => {
  const idAtleta = textoOpcional(inscripcion?.idAtleta);
  const idComp = textoOpcional(inscripcion?.idComp);

  if (esEdicion && (!idAtleta || !idComp)) {
    throw new Error(
      'No se puede actualizar la inscripción: faltan el atleta y la competencia.',
    );
  }

  const url = esEdicion
    ? `${API_URL}/${idAtleta}/${idComp}`
    : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(inscripcion),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarInscripcion = async (idAtleta, idComp) => {
  const res = await solicitar(
    `${API_URL}/${textoOpcional(idAtleta)}/${textoOpcional(idComp)}`,
    { method: 'DELETE' },
  );
  await manejarRespuesta(res);
  return true;
};
