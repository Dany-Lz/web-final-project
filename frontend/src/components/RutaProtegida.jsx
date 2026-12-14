import { Navigate } from 'react-router-dom';
import { useAuth } from '../auth/useAuth';

export default function RutaProtegida({ children, roles }) {
  const { estaAutenticado, rol } = useAuth();

  if (!estaAutenticado) {
    return <Navigate to="/login" replace />;
  }

  if (roles && !roles.includes(rol)) {
    return <Navigate to="/acceso-denegado" replace />;
  }

  return children;
}
