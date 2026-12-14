import { useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { resetearClave } from '../api/usuarioApi';
import CampoClave from './CampoClave';
import { useI18n } from '../i18n/useI18n.js';

export default function ModalResetClave({ isOpen, onClose, usuario, onGuardado }) {
  const { t } = useI18n();
  const [claveNueva, setClaveNueva] = useState('');
  const [touched, setTouched] = useState(false);
  const [guardando, setGuardando] = useState(false);

  if (!isOpen || !usuario) return null;

  const error =
    !claveNueva
      ? 'La nueva contraseña es obligatoria.'
      : claveNueva.length < 8 || claveNueva.length > 72
        ? 'La contraseña debe tener entre 8 y 72 caracteres.'
        : '';

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (error) {
      setTouched(true);
      return Swal.fire(
        t('Atención'),
        t('Por favor, corrija los errores en rojo antes de guardar.'),
        'warning',
      );
    }

    setGuardando(true);
    try {
      await resetearClave(usuario.id, claveNueva);
      await Swal.fire(
        t('¡Éxito!'),
        t('La contraseña se actualizó correctamente.'),
        'success',
      );
      setClaveNueva('');
      setTouched(false);
      onGuardado?.();
      onClose?.();
    } catch (err) {
      Swal.fire(t('Error del Servidor'), t(err.message), 'error');
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t('Resetear contraseña')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t('Cuenta')}</label>
            <input type="text" value={usuario.usuario} disabled />
          </div>

          <div className="form-group">
            <CampoClave
              id="reset-clave-nueva"
              name="claveNueva"
              label={t('Nueva contraseña *')}
              value={claveNueva}
              onChange={(e) => setClaveNueva(e.target.value)}
              onBlur={() => setTouched(true)}
              autoComplete="new-password"
              maxLength={72}
              inputClassName={touched && error ? 'input-with-error' : ''}
            />
            {touched && error && (
              <span className="input-error-text">{t(error)}</span>
            )}
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-cancelar" onClick={onClose}>
              {t('Cancelar')}
            </button>
            <button
              type="submit"
              className="btn-guardar"
              disabled={guardando}
              style={{
                opacity: guardando ? 0.6 : 1,
                cursor: guardando ? 'not-allowed' : 'pointer',
              }}
            >
              {t('Guardar')}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
