import {
  actualizarTokenSesion,
  leerSesion,
  limpiarSesion,
} from '../auth/sesion';
import { traducir } from '../i18n/traducir.js';

export const EVENTO_AVISO_CORREO = 'athelon:aviso-correo';
export const AVISO_CORREO_NO_CONFIRMADO = 'no-confirmado';

const MENSAJE_ERROR_RED = 'No se pudo conectar con el servidor.';
const MENSAJE_SESION_EXPIRADA = 'Tu sesión expiró. Inicia sesión nuevamente.';
const MENSAJE_ACCESO_DENEGADO = 'El acceso está denegado.';
const MENSAJE_ERROR_SERVIDOR = 'Ocurrió un error en el servidor.';

export function redirigir(ruta) {
  if (typeof window === 'undefined') return;
  const [rutaBase, consulta] = ruta.split('?');
  if (window.location.pathname === rutaBase && !consulta) return;
  window.history.pushState({}, '', ruta);
  window.dispatchEvent(new PopStateEvent('popstate'));
}

export async function leerMensajeError(res) {
  let mensaje = MENSAJE_ERROR_SERVIDOR;
  try {
    const datos = await res.json();
    mensaje = datos.mensaje || datos.message || mensaje;
  } catch {
    try {
      const texto = await res.text();
      if (texto) mensaje = texto.substring(0, 100);
    } catch {
      // Se conserva el mensaje por defecto.
    }
  }
  return traducir(mensaje);
}

export async function fetchAutenticado(
  url,
  opciones = {},
  { lanzarError = true } = {},
) {
  const sesion = leerSesion();
  let opcionesFinales = opciones;
  if (sesion?.token) {
    const headers = new Headers(opciones.headers || {});
    headers.set('Authorization', `Bearer ${sesion.token}`);
    opcionesFinales = { ...opciones, headers };
  }

  let res;
  try {
    res = Object.keys(opcionesFinales).length === 0
      ? await fetch(url)
      : await fetch(url, opcionesFinales);
  } catch (error) {
    if (error?.name === 'AbortError') throw error;
    throw Object.assign(new Error(traducir(MENSAJE_ERROR_RED)), {
      status: 0,
      causa: error,
    });
  }

  const renovado = typeof res.headers?.get === 'function'
    ? res.headers.get('X-Token-Renovado')
    : null;

  if (renovado) {
    actualizarTokenSesion(renovado);
  }

  const avisoCorreo = typeof res.headers?.get === 'function'
    ? res.headers.get('X-Aviso-Correo')
    : null;

  if (
    avisoCorreo === AVISO_CORREO_NO_CONFIRMADO &&
    typeof window !== 'undefined'
  ) {
    window.dispatchEvent(
      new CustomEvent(EVENTO_AVISO_CORREO, {
        detail: { tipo: AVISO_CORREO_NO_CONFIRMADO },
      }),
    );
  }

  if (res.status === 401) {
    limpiarSesion();
    redirigir('/login?sesion=expirada');
    throw Object.assign(
      new Error(traducir(MENSAJE_SESION_EXPIRADA)),
      { status: 401 },
    );
  }

  if (res.status === 403) {
    redirigir('/acceso-denegado');
    throw Object.assign(new Error(traducir(MENSAJE_ACCESO_DENEGADO)), {
      status: 403,
    });
  }

  if (!res.ok && lanzarError) {
    throw new Error(await leerMensajeError(res));
  }

  return res;
}
