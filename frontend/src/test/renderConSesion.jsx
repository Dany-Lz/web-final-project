import { render } from '@testing-library/react';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';

// Renderiza un componente dentro de una sesión autenticada de administrador,
// para que los listados que consultan el rol puedan mostrar sus acciones.
export function renderConSesion(ui, { rol = 'ADMINISTRADOR' } = {}) {
  localStorage.setItem(
    CLAVE_SESION,
    JSON.stringify({
      token: 'token-de-prueba',
      usuario: 'admin',
      correo: 'admin@example.com',
      rol,
    }),
  );

  return render(<AuthProvider>{ui}</AuthProvider>);
}
