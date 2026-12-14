import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/useAuth';

export default function RutaProtegida({ children, roles }) {
  const { estaAutenticado, rol } = useAuth();
  const location = useLocation();

  if (!estaAutenticado) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  if (roles && !roles.includes(rol)) {
    return <Navigate to="/acceso-denegado" replace />;
  }

  return children;
}
