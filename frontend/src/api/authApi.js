import { API_BASE } from '../config';
import { fetchAutenticado, leerMensajeError } from './http';

const API_URL = `${API_BASE}/auth`;

export async function login(credenciales) {
  const res = await fetch(`${API_URL}/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(credenciales),
  });

  if (!res.ok) {
    throw new Error(await leerMensajeError(res));
  }

  return res.json();
}

export async function logout() {
  await fetchAutenticado(`${API_URL}/logout`, { method: 'POST' });
}

export async function cambiarClave(datos) {
  await fetchAutenticado(`${API_URL}/cambiar-clave`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(datos),
  });
}
