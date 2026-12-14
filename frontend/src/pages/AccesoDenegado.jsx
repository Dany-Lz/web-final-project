import { Link } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '../auth/useAuth';
import './AccesoDenegado.css';
import { useI18n } from '../i18n/useI18n.js';

export default function AccesoDenegado() {
  const { t } = useI18n();
  const { estaAutenticado } = useAuth();

  return (
    <div className="acceso-denegado">
      <ShieldAlert size={80} color="#ea580c" />
      <h1>{t('Acceso denegado')}</h1>
      <p>{t('No tienes permisos para acceder a esta sección.')}</p>
      <Link to={estaAutenticado ? '/atletas' : '/login'} className="acceso-denegado__enlace">
        {t(
          estaAutenticado ? 'Volver al inicio' : 'Ir al inicio de sesión',
        )}
      </Link>
    </div>
  );
}
