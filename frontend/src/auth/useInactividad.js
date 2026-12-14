import { useEffect, useRef } from 'react';

const EVENTOS_ACTIVIDAD = ['mousemove', 'keydown', 'click', 'scroll', 'touchstart'];

export default function useInactividad({ onExpirar, tiempoMs = 30 * 60 * 1000, activo = true } = {}) {
  const callbackRef = useRef(onExpirar);

  useEffect(() => {
    callbackRef.current = onExpirar;
  }, [onExpirar]);

  useEffect(() => {
    if (!activo) return undefined;

    let temporizador;
    const reiniciar = () => {
      clearTimeout(temporizador);
      temporizador = setTimeout(() => {
        callbackRef.current?.();
      }, tiempoMs);
    };

    reiniciar();
    EVENTOS_ACTIVIDAD.forEach((evento) => window.addEventListener(evento, reiniciar));
    return () => {
      clearTimeout(temporizador);
      EVENTOS_ACTIVIDAD.forEach((evento) => window.removeEventListener(evento, reiniciar));
    };
  }, [activo, tiempoMs]);
}
