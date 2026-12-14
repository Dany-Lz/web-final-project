import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '../auth/useAuth';
import './AccesoDenegado.css';

export default function AccesoDenegado() {
  const { estaAutenticado } = useAuth();

  return (
    <div className="acceso-denegado">
      <ShieldAlert size={80} color="#ea580c" />
      <h1>Acceso denegado</h1>
      <p>No tienes permisos para acceder a esta sección.</p>
      <Link to={estaAutenticado ? '/atletas' : '/login'} className="acceso-denegado__enlace">
        {estaAutenticado ? 'Volver al inicio' : 'Ir al inicio de sesión'}
      </Link>
    </div>
  );
}
