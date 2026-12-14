import { API_BASE } from "../config";
import { fetchAutenticado } from "./http";

const API_URL = `${API_BASE}/paises`;

const solicitar = (url, opciones = {}) =>
  fetchAutenticado(url, opciones, { lanzarError: false });

// FunciÃ³n auxiliar para extraer el mensaje de error del backend
const manejarRespuesta = async (res) => {
  if (!res.ok) {
    let mensajeError = 'OcurriÃ³ un error en el servidor.';
    try {
      // Intentamos leer el JSON del backend
      const errorData = await res.json();
      mensajeError = errorData.mensaje || errorData.message || mensajeError;
    } catch {
      // Si no es JSON, leemos el texto plano
      try {
        const texto = await res.text();
        mensajeError = texto.substring(0, 100); // Mostrar los primeros 100 caracteres
      } catch {
        // Si todo falla, dejamos el mensaje por defecto
      }
    }
    throw new Error(mensajeError);
  }
  return res;
};

export const obtenerPaises = async () => {
  const res = await solicitar(API_URL);
  await manejarRespuesta(res);
  return res.json();
};

export const obtenerPais = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);
  await manejarRespuesta(res);
  return res.json();
};

export const consultarExistenciaPais = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`);

  // 404 significa que el ID estÃ¡ disponible para el alta.
  if (res.status === 404) return false;

  // Cualquier otro error se propaga con el mensaje del servidor.
  await manejarRespuesta(res);
  return true;
};

export const guardarPais = async (pais, esEdicion) => {
  const url = esEdicion ? `${API_URL}/${pais.id}` : API_URL;
  const method = esEdicion ? 'PUT' : 'POST';

  const res = await solicitar(url, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(pais),
  });

  await manejarRespuesta(res);
  return res.json();
};

export const eliminarPais = async (id) => {
  const res = await solicitar(`${API_URL}/${id}`, { method: 'DELETE' });
  await manejarRespuesta(res);
  return true; // Si no lanzÃ³ error, se eliminÃ³ bien
};

