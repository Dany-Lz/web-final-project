export const CLAVE_IDIOMA = 'athelon-idioma';
export const IDIOMAS = ['es', 'en'];

let idiomaActual = 'es';

function esIdiomaValido(idioma) {
  return idioma === 'es' || idioma === 'en';
}

export function detectarIdioma() {
  if (typeof navigator === 'undefined') {
    return 'es';
  }
  const preferido = navigator.languages?.[0] ?? navigator.language;
  return typeof preferido === 'string' && preferido.toLowerCase().startsWith('en')
    ? 'en'
    : 'es';
}

export function leerIdiomaGuardado() {
  try {
    if (typeof localStorage === 'undefined') {
      return null;
    }
    const guardado = localStorage.getItem(CLAVE_IDIOMA);
    return esIdiomaValido(guardado) ? guardado : null;
  } catch {
    return null;
  }
}

export function guardarIdioma(idioma) {
  if (!esIdiomaValido(idioma)) {
    return;
  }
  try {
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(CLAVE_IDIOMA, idioma);
    }
  } catch {
    // El idioma sigue funcionando durante la sesión.
  }
}

export function idiomaInicial() {
  return leerIdiomaGuardado() ?? detectarIdioma();
}

export function obtenerIdiomaActual() {
  return idiomaActual;
}

export function establecerIdiomaActual(idioma) {
  if (esIdiomaValido(idioma)) {
    idiomaActual = idioma;
  }
  return idiomaActual;
}
