import { useState } from 'react';
import { Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { Trophy } from 'lucide-react';
import { useAuth } from '../auth/useAuth';
import { login as iniciarSesion } from '../api/authApi';
import './Login.css';

export default function Login() {
  const { estaAutenticado, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const [usuario, setUsuario] = useState('');
  const [clave, setClave] = useState('');
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  const destino = location.state?.from?.pathname
    ? `${location.state.from.pathname}${location.state.from.search || ''}`
    : '/atletas';

  if (estaAutenticado) {
    return <Navigate to={destino} replace />;
  }

  const sesionExpirada = searchParams.get('sesion') === 'expirada';

  const handleSubmit = async (evento) => {
    evento.preventDefault();
    setError('');

    if (!usuario.trim() || !clave) {
      setError('El usuario y la contraseña son obligatorios.');
      return;
    }

    setEnviando(true);
    try {
      const datos = await iniciarSesion({ usuario: usuario.trim(), clave });
      login(datos);
      navigate(destino, { replace: true });
    } catch (err) {
      setError(err.message || 'Credenciales inválidas.');
    } finally {
      setEnviando(false);
    }
  };

  return (
    <div className="login">
      <div className="login__card">
        <div className="login__marca">
          <Trophy size={36} style={{ color: 'var(--color-primario)' }} />
          <span>SportApp</span>
        </div>
        <h1 className="login__titulo">Iniciar sesión</h1>
        <p className="login__subtitulo">
          Ingresa tus credenciales para acceder al sistema.
        </p>

        {sesionExpirada && (
          <p className="login__aviso" role="status">
            Tu sesión expiró. Inicia sesión nuevamente.
          </p>
        )}

        <form className="login__form" onSubmit={handleSubmit} noValidate>
          <label className="login__campo">
            <span>Usuario</span>
            <input
              type="text"
              name="usuario"
              autoComplete="username"
              value={usuario}
              onChange={(evento) => setUsuario(evento.target.value)}
              placeholder="Tu usuario"
            />
          </label>

          <label className="login__campo">
            <span>Contraseña</span>
            <input
              type="password"
              name="clave"
              autoComplete="current-password"
              value={clave}
              onChange={(evento) => setClave(evento.target.value)}
              placeholder="Tu contraseña"
            />
          </label>

          {error && (
            <p className="login__error" role="alert">
              {error}
            </p>
          )}

          <button className="login__boton" type="submit" disabled={enviando}>
            {enviando ? 'Ingresando...' : 'Iniciar sesión'}
          </button>
        </form>
      </div>
    </div>
  );
}
