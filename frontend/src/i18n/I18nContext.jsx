import { useCallback, useEffect, useMemo, useState } from 'react';
import { ContextoI18n } from './contextoI18n.js';
import {
  establecerIdiomaActual,
  guardarIdioma,
  idiomaInicial,
} from './idiomaActual.js';
import { traducir } from './traducir.js';

export function I18nProvider({ children }) {
  const [idioma, setIdioma] = useState(() => {
    const inicial = idiomaInicial();
    establecerIdiomaActual(inicial);
    return inicial;
  });

  const cambiarIdioma = useCallback((nuevoIdioma) => {
    if (nuevoIdioma !== 'es' && nuevoIdioma !== 'en') {
      return;
    }
    setIdioma(nuevoIdioma);
    establecerIdiomaActual(nuevoIdioma);
    guardarIdioma(nuevoIdioma);
  }, []);

  const t = useCallback(
    (texto, params) => traducir(texto, params, idioma),
    [idioma],
  );

  useEffect(() => {
    if (typeof document === 'undefined') {
      return;
    }
    document.documentElement.lang = idioma;
    document.title = traducir('Athelon | Gestión de Competencias', null, idioma);
  }, [idioma]);

  const valor = useMemo(
    () => ({ idioma, t, cambiarIdioma }),
    [idioma, t, cambiarIdioma],
  );

  return (
    <ContextoI18n.Provider value={valor}>{children}</ContextoI18n.Provider>
  );
}
