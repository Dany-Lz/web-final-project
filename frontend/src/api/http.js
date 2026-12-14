import {
  actualizarTokenSesion,
  leerSesion,
  limpiarSesion,
} from '../auth/sesion';

export function redirigir(ruta) {
  if (typeof window === 'undefined') return;
  const [rutaBase, consulta] = ruta.split('?');
  if (window.location.pathname === rutaBase && !consulta) return;
  window.history.pushState({}, '', ruta);
  window.dispatchEvent(new PopStateEvent('popstate'));
}

export async function leerMensajeError(res) {
  let mensaje = 'Ocurrió un error en el servidor.';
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
  return mensaje;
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

  const res = Object.keys(opcionesFinales).length === 0
    ? await fetch(url)
    : await fetch(url, opcionesFinales);
  const renovado = typeof res.headers?.get === 'function'
    ? res.headers.get('X-Token-Renovado')
    : null;

  if (renovado) {
    actualizarTokenSesion(renovado);
  }

  if (res.status === 401) {
    limpiarSesion();
    redirigir('/login?sesion=expirada');
    throw Object.assign(
      new Error('Tu sesión expiró. Inicia sesión nuevamente.'),
      { status: 401 },
    );
  }

  if (res.status === 403) {
    redirigir('/acceso-denegado');
    throw Object.assign(new Error('El acceso está denegado.'), { status: 403 });
  }

  if (!res.ok && lanzarError) {
    throw new Error(await leerMensajeError(res));
  }

  return res;
}
