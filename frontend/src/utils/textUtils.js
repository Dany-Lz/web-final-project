/**
 * Normaliza un texto para búsquedas:
 * - Elimina tildes y diacríticos (á -> a, ñ -> n, ü -> u).
 * - Convierte todo a minúsculas.
 * - Elimina espacios en blanco al inicio y al final.
 * 
 * @param {string} texto - El texto a normalizar.
 * @returns {string} El texto normalizado.
 */
export const normalizarTexto = (texto) => {
  if (!texto) return "";
  
  return texto
    .normalize("NFD") // Descompone caracteres acentuados
    .replace(/[\u0300-\u036f]/g, "") // Elimina los acentos
    .toLowerCase() // Convierte a minúsculas
    .trim(); // Limpia espacios extremos
};