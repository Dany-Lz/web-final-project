import { API_BASE } from '../config';
import { fetchAutenticado, leerMensajeError } from './http';

const API_URL = `${API_BASE}/usuarios`;

const manejarRespuesta = async (res) => {
  if (!res.ok) {
    const error = new Error(await leerMensajeError(res));
    error.status = res.status;
    throw error;
  }
  return res;
};

const solicitar = (url, opciones = {}) =>
  fetchAutenticado(url, opciones, { lanzarError: false })
    .then(manejarRespuesta);

export async function obtenerUsuarios() {
  const res = await solicitar(API_URL);
  return res.json();
}

export async function crearUsuario(datos) {
  const res = await solicitar(API_URL, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(datos),
  });
  return res.json();
}

export async function cambiarRol(id, rol) {
  const res = await solicitar(`${API_URL}/${id}/rol`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ rol }),
  });
  return res.json();
}

export async function cambiarEstado(id, activo) {
  const res = await solicitar(`${API_URL}/${id}/estado`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ activo }),
  });
  return res.json();
}

export async function resetearClave(id, claveNueva) {
  await solicitar(`${API_URL}/${id}/reset-clave`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ claveNueva }),
  });
}
