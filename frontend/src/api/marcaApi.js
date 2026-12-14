import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/marcas`;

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

export const obtenerMarcas = async ({
  page = 0,
  size = 10,
  busqueda = '',
  idTipoPrueba = '',
  signal,
} = {}) => {
  const params = new URLSearchParams();
  params.set('page', String(page));
  params.set('size', String(size));

  const termino = textoOpcional(busqueda);
  if (termino) {
    params.set('busqueda', termino);
  }

  const tipo = textoOpcional(idTipoPrueba);
  if (tipo) {
    params.set('idTipoPrueba', tipo);
  }

  const res = await solicitar(`${API_URL}?${params.toString()}`, { signal });
  await manejarRespuesta(res);
  return res.json();
};

export const obtenerMarca = async (idMarca) => {
  const res = await solicitar(`${API_URL}/${textoOpcional(idMarca)}`);
  await manejarRespuesta(res);
  return res.json();
};

export const guardarMarca = async (marca, esEdicion) => {
  const idMarca = textoOpcional(marca?.idMarca);

  if (esEdicion && !idMarca) {
    throw new Error('No se puede actualizar la marca: falta el ID.');
  }

  const url = esEdicion ? `${API_URL}/${idMarca}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(marca),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarMarca = async (idMarca) => {
  const res = await solicitar(`${API_URL}/${textoOpcional(idMarca)}`, {
    method: 'DELETE',
  });
  await manejarRespuesta(res);
  return true;
};
