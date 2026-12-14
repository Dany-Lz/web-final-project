import { useState } from 'react';
import { KeyRound } from 'lucide-react';
import { cambiarClave } from '../api/authApi';
import CampoClave from '../components/CampoClave';
import { useI18n } from '../i18n/useI18n.js';

export default function CambiarClave() {
  const { t } = useI18n();
  const [formData, setFormData] = useState({
    claveActual: '',
    claveNueva: '',
    confirmacion: '',
  });
  const [errores, setErrores] = useState({});
  const [mensaje, setMensaje] = useState('');
  const [errorServidor, setErrorServidor] = useState('');
  const [guardando, setGuardando] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    setErrores((prev) => ({ ...prev, [name]: '' }));
    setErrorServidor('');
    setMensaje('');
  };

  const validar = () => {
    const nuevos = {};
    if (!formData.claveActual) {
      nuevos.claveActual = 'La contraseña actual es obligatoria.';
    }
    if (!formData.claveNueva) {
      nuevos.claveNueva = 'La nueva contraseña es obligatoria.';
    } else if (
      formData.claveNueva.length < 8 ||
      formData.claveNueva.length > 72
    ) {
      nuevos.claveNueva = 'La contraseña debe tener entre 8 y 72 caracteres.';
    }
    if (formData.confirmacion !== formData.claveNueva) {
      nuevos.confirmacion = 'La confirmación no coincide con la nueva contraseña.';
    }
    return nuevos;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const nuevosErrores = validar();
    setErrores(nuevosErrores);
    setErrorServidor('');
    setMensaje('');

    if (Object.keys(nuevosErrores).length > 0) return;

    setGuardando(true);
    try {
      await cambiarClave({
        claveActual: formData.claveActual,
        claveNueva: formData.claveNueva,
      });
      setFormData({ claveActual: '', claveNueva: '', confirmacion: '' });
      setMensaje('La contraseña se actualizó correctamente.');
    } catch (err) {
      setErrorServidor(err.message || 'No se pudo cambiar la contraseña.');
    } finally {
      setGuardando(false);
    }
  };

  const inputClass = (campo) => (errores[campo] ? 'input-with-error' : '');

  return (
    <div style={{ maxWidth: '520px' }}>
      <div className="page-header">
        <h1 className="page-title">{t('Cambiar contraseña')}</h1>
      </div>

      <div className="tabla-card" style={{ padding: '2rem' }}>
        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <CampoClave
              id="cambiar-clave-actual"
              name="claveActual"
              label={t('Contraseña actual *')}
              value={formData.claveActual}
              onChange={handleChange}
              autoComplete="current-password"
              maxLength={72}
              inputClassName={inputClass('claveActual')}
            />
            {errores.claveActual && (
              <span className="input-error-text">
                {t(errores.claveActual)}
              </span>
            )}
          </div>

          <div className="form-group">
            <CampoClave
              id="cambiar-clave-nueva"
              name="claveNueva"
              label={t('Nueva contraseña *')}
              value={formData.claveNueva}
              onChange={handleChange}
              autoComplete="new-password"
              maxLength={72}
              inputClassName={inputClass('claveNueva')}
            />
            {errores.claveNueva && (
              <span className="input-error-text">
                {t(errores.claveNueva)}
              </span>
            )}
          </div>

          <div className="form-group">
            <CampoClave
              id="cambiar-clave-confirmacion"
              name="confirmacion"
              label={t('Confirmar nueva contraseña *')}
              value={formData.confirmacion}
              onChange={handleChange}
              autoComplete="new-password"
              maxLength={72}
              inputClassName={inputClass('confirmacion')}
            />
            {errores.confirmacion && (
              <span className="input-error-text">
                {t(errores.confirmacion)}
              </span>
            )}
          </div>

          {errorServidor && (
            <p className="input-error-text" role="alert">
              {t(errorServidor)}
            </p>
          )}
          {mensaje && (
            <p style={{ color: '#15803d', fontWeight: 600 }} role="status">
              {t(mensaje)}
            </p>
          )}

          <div className="modal-footer">
            <button
              type="submit"
              className="btn-guardar"
              disabled={guardando}
              style={{
                opacity: guardando ? 0.6 : 1,
                cursor: guardando ? 'not-allowed' : 'pointer',
              }}
            >
              <KeyRound size={18} style={{ marginRight: '0.5rem' }} />
              {t('Cambiar contraseña')}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
