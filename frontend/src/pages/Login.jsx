import { useState } from 'react';
import { Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../auth/useAuth';
import { login as iniciarSesion } from '../api/authApi';
import CampoClave from '../components/CampoClave';
import LogoAthelon from '../components/LogoAthelon';
import SelectorIdioma from '../i18n/SelectorIdioma.jsx';
import { useI18n } from '../i18n/useI18n.js';
import './Login.css';

export default function Login() {
  const { t } = useI18n();
  const { estaAutenticado, login } = useAuth();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const [usuario, setUsuario] = useState('');
  const [clave, setClave] = useState('');
  const [error, setError] = useState('');
  const [enviando, setEnviando] = useState(false);

  const destino = '/atletas';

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
          <LogoAthelon size={44} title="Athelon" />
          <span className="login__nombre">Athelon</span>
        </div>
        <h1 className="login__titulo">{t('Iniciar sesión')}</h1>
        <p className="login__subtitulo">
          {t('Ingresa tus credenciales para acceder al sistema.')}
        </p>

        <SelectorIdioma className="selector-idioma--login" />

        {sesionExpirada && (
          <p className="login__aviso" role="status">
            {t('Tu sesión expiró. Inicia sesión nuevamente.')}
          </p>
        )}

        <form className="login__form" onSubmit={handleSubmit} noValidate>
          <label className="login__campo">
            <span>{t('Usuario')}</span>
            <input
              type="text"
              name="usuario"
              autoComplete="username"
              value={usuario}
              onChange={(evento) => setUsuario(evento.target.value)}
              placeholder={t('Tu usuario')}
            />
          </label>

          <CampoClave
            id="login-clave"
            name="clave"
            label={t('Contraseña')}
            autoComplete="current-password"
            value={clave}
            onChange={(evento) => setClave(evento.target.value)}
            placeholder={t('Tu contraseña')}
            className="login__campo"
          />

          {error && (
            <p className="login__error" role="alert">
              {t(error)}
            </p>
          )}

          <button className="login__boton" type="submit" disabled={enviando}>
            {enviando ? t('Ingresando...') : t('Iniciar sesión')}
          </button>
        </form>
      </div>
    </div>
  );
}
