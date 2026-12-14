import { useEffect, useState } from 'react';

const CONSULTA_MOVIL = '(max-width: 767px), (max-width: 1024px) and (max-height: 520px) and (orientation: landscape)';

function coincideConsulta() {
  if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
    return false;
  }

  return window.matchMedia(CONSULTA_MOVIL).matches;
}

export default function useEsMovil() {
  const [esMovil, setEsMovil] = useState(coincideConsulta);

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return undefined;
    }

    const consulta = window.matchMedia(CONSULTA_MOVIL);

    const actualizar = (evento) => setEsMovil(evento.matches);

    if (typeof consulta.addEventListener === 'function') {
      consulta.addEventListener('change', actualizar);
      return () => consulta.removeEventListener('change', actualizar);
    }

    consulta.addListener(actualizar);
    return () => consulta.removeListener(actualizar);
  }, []);

  return esMovil;
}
