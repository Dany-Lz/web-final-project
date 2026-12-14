export const CLAVE_SESION = 'sportapp-sesion';
export const EVENTO_SESION_CERRADA = 'sportapp-sesion-cerrada';
export const EVENTO_TOKEN_RENOVADO = 'sportapp-token-renovado';

export function leerSesion() {
  try {
    const crudo = window.localStorage.getItem(CLAVE_SESION);
    if (!crudo) return null;
    const sesion = JSON.parse(crudo);
    return sesion && sesion.token ? sesion : null;
  } catch {
    return null;
  }
}

export function guardarSesion(sesion) {
  window.localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
}

export function limpiarSesion() {
  window.localStorage.removeItem(CLAVE_SESION);
  window.dispatchEvent(new CustomEvent(EVENTO_SESION_CERRADA));
}

export function actualizarTokenSesion(token) {
  const sesion = leerSesion();
  if (!sesion) return;
  guardarSesion({ ...sesion, token });
  window.dispatchEvent(new CustomEvent(EVENTO_TOKEN_RENOVADO, { detail: token }));
}
