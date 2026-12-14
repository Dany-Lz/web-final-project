import { API_BASE } from '../config';
import { fetchAutenticado } from './http';

const API_URL = `${API_BASE}/ciudades`;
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

export const obtenerCiudades = async ({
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

export const obtenerTodasLasCiudades = async ({ signal } = {}) => {
  const primera = await obtenerCiudades({
    page: 0,
    size: TAMANO_CATALOGO,
    signal,
  });

  const totalPages = Number(primera?.totalPages ?? 0);
  if (totalPages <= 1) return primera?.content ?? [];

  const paginasRestantes = await Promise.all(
    Array.from({ length: totalPages - 1 }, (_, indice) =>
      obtenerCiudades({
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

export const obtenerCiudad = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);
  await manejarRespuesta(res);
  return res.json();
};

export const consultarExistenciaCiudad = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);

  // 404 significa que el ID estÃ¡ disponible para el alta.
  if (res.status === 404) return false;

  // Cualquier otro error se propaga con el mensaje del servidor.
  await manejarRespuesta(res);
  return true;
};

export const consultarUnicidadCiudad = async ({
  nombre,
  idPais,
  idExcluir,
} = {}) => {
  const params = new URLSearchParams();
  params.set('nombre', (nombre ?? '').trim());
  params.set('idPais', (idPais ?? '').trim());

  const excluir = (idExcluir ?? '').trim();
  if (excluir) {
    params.set('idExcluir', excluir);
  }

  const res = await solicitar(`${API_URL}/unicidad?${params.toString()}`);
  await manejarRespuesta(res);
  return res.json();
};

export const guardarCiudad = async (ciudad, esEdicion) => {
  const url = esEdicion ? `${API_URL}/${ciudad.id}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(ciudad),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarCiudad = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`, { method: 'DELETE' });
  await manejarRespuesta(res);
  return true;
};

