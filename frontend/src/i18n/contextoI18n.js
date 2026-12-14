import { createContext } from 'react';
import { interpolar } from './traducir.js';

export const ContextoI18n = createContext({
  idioma: 'es',
  t: (texto, params) => interpolar(texto, params),
  cambiarIdioma: () => {},
});
