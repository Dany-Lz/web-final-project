import { Link } from "react-router-dom";
import { AlertTriangle } from "lucide-react";
import { useI18n } from "../i18n/useI18n.js";

export default function NotFound() {
  const { t } = useI18n();

  return (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', height: '80vh', textAlign: 'center' }}>
      <AlertTriangle size={80} color="#ea580c" />
      <h1 style={{ fontSize: '4rem', margin: '10px 0' }}>404</h1>
      <h2>{t('Página no encontrada')}</h2>
      <p style={{ color: '#64748b', marginBottom: '20px' }}>
        {t('La sección que buscas no existe o aún no ha sido implementada.')}
      </p>
      <Link to="/" style={{ padding: '10px 20px', backgroundColor: '#1C6087', color: 'white', borderRadius: '5px', textDecoration: 'none' }}>
        {t('Volver al Inicio')}
      </Link>
    </div>
  );
}