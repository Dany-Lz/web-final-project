import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/sedes`;
const TAMANO_CATALOGO = 100;

const solicitar = (url, opciones = {}) =>
  fetchAutenticado(url, opciones, { lanzarError: false });

const manejarRespuesta = async (res) => {
  if (!res.ok) {
    let mensajeError = 'OcurriÃ³ un error en el servidor.';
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
    throw new Error(mensajeError);
  }
  return res;
};

export const obtenerSedes = async ({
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

export const obtenerTodasLasSedes = async ({ signal } = {}) => {
  const primera = await obtenerSedes({
    page: 0,
    size: TAMANO_CATALOGO,
    signal,
  });

  const totalPages = Number(primera?.totalPages ?? 0);
  if (totalPages <= 1) return primera?.content ?? [];

  const paginasRestantes = await Promise.all(
    Array.from({ length: totalPages - 1 }, (_, indice) =>
      obtenerSedes({
        page: indice + 1,
        size: TAMANO_CATALOGO,
        signal,
      }),
    ),
  );

  return [
    ...(primera?.content ?? []),
    ...paginasRestantes.flatMap((pagina) => pagina?.content ?? []),
  ];
};

export const obtenerSede = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);
  await manejarRespuesta(res);
  return res.json();
};

export const consultarExistenciaSede = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);

  // 404 significa que el ID estÃ¡ disponible para el alta.
  if (res.status === 404) return false;

  // Cualquier otro error se propaga con el mensaje del servidor.
  await manejarRespuesta(res);
  return true;
};

export const consultarUnicidadSede = async ({
  nombre,
  idCiudad,
  idExcluir,
} = {}) => {
  const params = new URLSearchParams();
  params.set('nombre', (nombre ?? '').trim());
  params.set('idCiudad', (idCiudad ?? '').trim());

  const excluir = (idExcluir ?? '').trim();
  if (excluir) {
    params.set('idExcluir', excluir);
  }

  const res = await solicitar(`${API_URL}/unicidad?${params.toString()}`);
  await manejarRespuesta(res);
  return res.json();
};

export const guardarSede = async (sede, esEdicion) => {
  const url = esEdicion ? `${API_URL}/${sede.id}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(sede),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarSede = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`, { method: 'DELETE' });
  await manejarRespuesta(res);
  return true;
};

