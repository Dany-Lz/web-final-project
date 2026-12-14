const valorConfigurado = import.meta.env?.VITE_API_URL;
const valorLimpio =
  typeof valorConfigurado === 'string' ? valorConfigurado.trim() : '';

export const API_BASE = (valorLimpio || '/api').replace(/\/+$/, '');
