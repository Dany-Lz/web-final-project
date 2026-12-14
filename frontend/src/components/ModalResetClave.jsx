import { useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { resetearClave } from '../api/usuarioApi';

export default function ModalResetClave({ isOpen, onClose, usuario, onGuardado }) {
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
        'Atención',
        'Por favor, corrija los errores en rojo antes de guardar.',
        'warning',
      );
    }

    setGuardando(true);
    try {
      await resetearClave(usuario.id, claveNueva);
      await Swal.fire(
        '¡Éxito!',
        'La contraseña se actualizó correctamente.',
        'success',
      );
      setClaveNueva('');
      setTouched(false);
      onGuardado?.();
      onClose?.();
    } catch (err) {
      Swal.fire('Error del Servidor', err.message, 'error');
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>Resetear contraseña</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>Cuenta</label>
            <input type="text" value={usuario.usuario} disabled />
          </div>

          <div className="form-group">
            <label>Nueva contraseña *</label>
            <input
              type="password"
              value={claveNueva}
              onChange={(e) => setClaveNueva(e.target.value)}
              onBlur={() => setTouched(true)}
              maxLength={72}
              className={touched && error ? 'input-with-error' : ''}
            />
            {touched && error && (
              <span className="input-error-text">{error}</span>
            )}
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-cancelar" onClick={onClose}>
              Cancelar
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
              Guardar
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
