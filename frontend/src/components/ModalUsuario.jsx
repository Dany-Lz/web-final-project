import { useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { crearUsuario } from '../api/usuarioApi';
import CampoClave from './CampoClave';
import { useI18n } from '../i18n/useI18n.js';

const ROLES = ['CONSULTOR', 'ORGANIZADOR', 'ADMINISTRADOR'];
const PATRON_USUARIO = /^[\p{L}0-9._-]{3,50}$/u;
const PATRON_CORREO = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

const estadoInicial = {
  usuario: '',
  correo: '',
  clave: '',
  rol: 'CONSULTOR',
};

const validar = ({ usuario, correo, clave, rol }) => {
  const errores = {};

  if (!usuario.trim()) {
    errores.usuario = 'El usuario es obligatorio.';
  } else if (!PATRON_USUARIO.test(usuario.trim())) {
    errores.usuario =
      'El usuario debe tener entre 3 y 50 caracteres, sin espacios, y solo letras, números, punto, guion o guion bajo.';
  }

  if (!correo.trim()) {
    errores.correo = 'El correo es obligatorio.';
  } else if (correo.length > 254 || !PATRON_CORREO.test(correo.trim())) {
    errores.correo = 'El correo electrónico no tiene un formato válido.';
  }

  if (!clave) {
    errores.clave = 'La contraseña es obligatoria.';
  } else if (clave.length < 8 || clave.length > 72) {
    errores.clave = 'La contraseña debe tener entre 8 y 72 caracteres.';
  }

  if (!ROLES.includes(rol)) {
    errores.rol = 'El rol es obligatorio.';
  }

  return errores;
};

export default function ModalUsuario({ isOpen, onClose, onGuardado }) {
  const { t } = useI18n();
  const [formData, setFormData] = useState(estadoInicial);
  const [touched, setTouched] = useState({});
  const [guardando, setGuardando] = useState(false);

  if (!isOpen) return null;

  const errores = validar(formData);
  const isFormValid = Object.keys(errores).length === 0;

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleBlur = (e) => {
    const { name } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!isFormValid) {
      setTouched({ usuario: true, correo: true, clave: true, rol: true });
      return Swal.fire(
        t('Atención'),
        t('Por favor, corrija los errores en rojo antes de guardar.'),
        'warning',
      );
    }

    setGuardando(true);
    try {
      await crearUsuario({
        usuario: formData.usuario.trim(),
        correo: formData.correo.trim(),
        clave: formData.clave,
        rol: formData.rol,
      });
      await Swal.fire(
        t('¡Éxito!'),
        t('Cuenta creada correctamente.'),
        'success',
      );
      setFormData(estadoInicial);
      setTouched({});
      onGuardado?.();
      onClose?.();
    } catch (error) {
      Swal.fire(t('Error del Servidor'), t(error.message), 'error');
    } finally {
      setGuardando(false);
    }
  };

  const renderError = (campo) => {
    if (touched[campo] && errores[campo]) {
      return <span className="input-error-text">{t(errores[campo])}</span>;
    }
    return null;
  };

  const inputClass = (campo) =>
    touched[campo] && errores[campo] ? 'input-with-error' : '';

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t('Nuevo Usuario')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t('Usuario *')}</label>
            <input
              type="text"
              name="usuario"
              value={formData.usuario}
              onChange={handleChange}
              onBlur={handleBlur}
              maxLength={50}
              className={inputClass('usuario')}
            />
            {renderError('usuario')}
          </div>

          <div className="form-group">
            <label>{t('Correo electrónico *')}</label>
            <input
              type="email"
              name="correo"
              value={formData.correo}
              onChange={handleChange}
              onBlur={handleBlur}
              maxLength={254}
              className={inputClass('correo')}
            />
            {renderError('correo')}
          </div>

          <div className="form-group">
            <CampoClave
              id="usuario-clave"
              name="clave"
              label={t('Contraseña *')}
              value={formData.clave}
              onChange={handleChange}
              onBlur={handleBlur}
              autoComplete="new-password"
              maxLength={72}
              inputClassName={inputClass('clave')}
            />
            {renderError('clave')}
          </div>

          <div className="form-group">
            <label>{t('Rol *')}</label>
            <select
              name="rol"
              value={formData.rol}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass('rol')}
            >
              {ROLES.map((rol) => (
                <option key={rol} value={rol}>
                  {t(rol)}
                </option>
              ))}
            </select>
            {renderError('rol')}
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
