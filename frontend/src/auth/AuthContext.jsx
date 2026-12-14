import { useEffect, useState } from 'react';
import { ContextoAuth } from './contextoAuth';
import {
  actualizarTokenSesion,
  EVENTO_SESION_CERRADA,
  EVENTO_TOKEN_RENOVADO,
  guardarSesion,
  leerSesion,
  limpiarSesion,
} from './sesion';

export function AuthProvider({ children }) {
  const [sesion, setSesion] = useState(() => leerSesion());

  useEffect(() => {
    const alCerrarSesion = () => setSesion(null);
    const alRenovarToken = (evento) => {
      setSesion((actual) => (actual ? { ...actual, token: evento.detail } : actual));
    };

    window.addEventListener(EVENTO_SESION_CERRADA, alCerrarSesion);
    window.addEventListener(EVENTO_TOKEN_RENOVADO, alRenovarToken);
    return () => {
      window.removeEventListener(EVENTO_SESION_CERRADA, alCerrarSesion);
      window.removeEventListener(EVENTO_TOKEN_RENOVADO, alRenovarToken);
    };
  }, []);

  const login = (datos) => {
    const nuevaSesion = {
      token: datos.token,
      usuario: datos.usuario,
      correo: datos.correo,
      rol: datos.rol,
    };
    guardarSesion(nuevaSesion);
    setSesion(nuevaSesion);
  };

  const logout = () => {
    limpiarSesion();
    setSesion(null);
  };

  const actualizarToken = (token) => {
    actualizarTokenSesion(token);
    setSesion((actual) => (actual ? { ...actual, token } : actual));
  };

  const rol = sesion?.rol ?? null;
  const esAdministrador = rol === 'ADMINISTRADOR';
  const esOrganizador = rol === 'ORGANIZADOR';
  const puedeGestionar = esAdministrador || esOrganizador;

  const valor = {
    sesion,
    token: sesion?.token ?? null,
    usuario: sesion?.usuario ?? null,
    correo: sesion?.correo ?? null,
    rol,
    esAdministrador,
    esOrganizador,
    puedeGestionar,
    estaAutenticado: Boolean(sesion?.token),
    login,
    logout,
    actualizarToken,
  };

  return <ContextoAuth.Provider value={valor}>{children}</ContextoAuth.Provider>;
}
