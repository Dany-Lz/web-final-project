import { EN } from './textos/en.js';
import { obtenerIdiomaActual } from './idiomaActual.js';

export function interpolar(texto, params = {}) {
  if (typeof texto !== 'string') {
    return texto;
  }
  return texto.replace(/\{(\w+)\}/g, (coincidencia, clave) => {
    const valor = params?.[clave];
    return valor === undefined || valor === null ? coincidencia : String(valor);
  });
}

export function traducir(texto, params, idioma = obtenerIdiomaActual()) {
  if (typeof texto !== 'string') {
    return texto;
  }
  const traduccion = idioma === 'en' ? EN[texto] : undefined;
  return interpolar(traduccion ?? texto, params);
}
