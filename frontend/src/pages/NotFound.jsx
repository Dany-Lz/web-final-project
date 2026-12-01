import { Link } from "react-router-dom";
import { AlertTriangle } from "lucide-react";

export default function NotFound() {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', height: '80vh', textAlign: 'center' }}>
      <AlertTriangle size={80} color="#ea580c" />
      <h1 style={{ fontSize: '4rem', margin: '10px 0' }}>404</h1>
      <h2>Página no encontrada</h2>
      <p style={{ color: '#64748b', marginBottom: '20px' }}>
        La sección que buscas no existe o aún no ha sido implementada.
      </p>
      <Link to="/" style={{ padding: '10px 20px', backgroundColor: '#1C6087', color: 'white', borderRadius: '5px', textDecoration: 'none' }}>
        Volver al Inicio
      </Link>
    </div>
  );
}