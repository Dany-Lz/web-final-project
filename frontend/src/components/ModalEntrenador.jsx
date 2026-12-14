import { useRef, useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import {
  consultarExistenciaEntrenador,
  guardarEntrenador,
} from '../api/entrenadorApi';
import {
  normalizarEntrenador,
  normalizarTexto,
  validarCampo,
  validarFormulario,
} from '../utils/validacionesEntrenador';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_CI_EXISTENTE = 'Ya existe un entrenador con este CI.';
const MENSAJE_ERROR_SERVIDOR = 'Ocurrió un error inesperado en el servidor.';

const construirEstadoInicial = (entrenadorEditar) => ({
  ci: entrenadorEditar?.ci || '',
  nombre: entrenadorEditar?.nombre || '',
  apellidos: entrenadorEditar?.apellidos || '',
  direccion: entrenadorEditar?.direccion || '',
});

const campoDeMensaje = (mensaje) => {
  if (/^El CI del entrenador/i.test(mensaje)) return 'ci';
  if (/^El nombre del entrenador/i.test(mensaje)) return 'nombre';
  if (/^Los apellidos del entrenador/i.test(mensaje)) return 'apellidos';
  if (/^La dirección/i.test(mensaje)) return 'direccion';
  return '';
};

export default function ModalEntrenador({
  isOpen,
  onClose,
  entrenadorEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(entrenadorEditar);

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(entrenadorEditar),
  );
  const [touched, setTouched] = useState({});
  const [ciExistente, setCiExistente] = useState(false);
  const [verificandoCi, setVerificandoCi] = useState(false);
  const [erroresServidor, setErroresServidor] = useState({});

  const solicitudCiRef = useRef(0);

  if (!isOpen) return null;

  const getFieldError = (name, value) => {
    if (name === 'ci' && esEdicion) return '';

    const error = validarCampo(name, value, { esEdicion });
    if (error) return error;
    if (erroresServidor[name]) return erroresServidor[name];
    if (name === 'ci' && ciExistente) return MENSAJE_CI_EXISTENTE;
    return '';
  };

  const resultado = validarFormulario(formData, { esEdicion });
  const errores = { ...resultado.errores, ...erroresServidor };
  if (!esEdicion && ciExistente && !errores.ci) {
    errores.ci = MENSAJE_CI_EXISTENTE;
  }
  const isFormValid = Object.keys(errores).length === 0 && !verificandoCi;

  const verificarExistencia = async (valor) => {
    if (esEdicion) return;

    const ci = normalizarTexto(valor);
    if (validarCampo('ci', ci) !== '') {
      setCiExistente(false);
      return;
    }

    const solicitud = solicitudCiRef.current + 1;
    solicitudCiRef.current = solicitud;
    setVerificandoCi(true);

    try {
      const existe = await consultarExistenciaEntrenador(ci);
      if (solicitud !== solicitudCiRef.current) return;
      setCiExistente(existe);
    } catch {
      // Un fallo de red no bloquea el guardado: el backend decide.
      if (solicitud === solicitudCiRef.current) setCiExistente(false);
    } finally {
      if (solicitud === solicitudCiRef.current) setVerificandoCi(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;

    if (name === 'ci') {
      solicitudCiRef.current += 1;
      setVerificandoCi(false);
      setCiExistente(false);
    }

    if (erroresServidor[name]) {
      setErroresServidor((prev) => ({ ...prev, [name]: '' }));
    }

    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleBlur = (e) => {
    const { name, value } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));
    if (name === 'ci') verificarExistencia(value);
  };

  const ubicarErrorServidor = (mensaje) => {
    if (/Ya existe un entrenador con (el CI|este CI)/i.test(mensaje)) {
      setCiExistente(true);
      setTouched((prev) => ({ ...prev, ci: true }));
      return true;
    }

    const campo = campoDeMensaje(mensaje);
    if (campo) {
      setErroresServidor((prev) => ({ ...prev, [campo]: mensaje }));
      setTouched((prev) => ({ ...prev, [campo]: true }));
      return true;
    }

    return false;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!isFormValid) {
      const allTouched = Object.keys(formData).reduce(
        (acc, key) => ({ ...acc, [key]: true }),
        {},
      );
      setTouched(allTouched);
      return Swal.fire(
        t('Atención'),
        t('Por favor, corrija los errores en rojo antes de guardar.'),
        'warning',
      );
    }

    const normalizado = normalizarEntrenador(formData);
    const payload = {
      ci: normalizado.ci,
      nombre: normalizado.nombre,
      apellidos: normalizado.apellidos,
      direccion: normalizado.direccion || null,
    };

    try {
      await guardarEntrenador(payload, esEdicion);
      Swal.fire(
        t('¡Éxito!'),
        t(`Entrenador ${esEdicion ? 'actualizado' : 'creado'} correctamente.`),
        'success',
      );
      onGuardado?.();
      onClose?.();
    } catch (error) {
      const mensaje = error?.message || MENSAJE_ERROR_SERVIDOR;
      if (ubicarErrorServidor(mensaje)) return;
      Swal.fire(t('Error del Servidor'), t(mensaje), 'error');
    }
  };

  const renderError = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    if (touched[fieldName] && error) {
      return <span className="input-error-text">{t(error)}</span>;
    }
    return null;
  };

  const inputClass = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    return touched[fieldName] && error ? 'input-with-error' : '';
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t(esEdicion ? 'Editar Entrenador' : 'Nuevo Entrenador')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t('CI *')}</label>
            <input
              type="text"
              name="ci"
              value={formData.ci}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={esEdicion}
              className={inputClass('ci')}
            />
            {renderError('ci')}
            {!esEdicion && verificandoCi && (
              <span className="input-error-text">{t('Verificando CI...')}</span>
            )}
          </div>

          <div className="form-row">
            <div className="form-group">
              <label>{t('Nombre *')}</label>
              <input
                type="text"
                name="nombre"
                value={formData.nombre}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass('nombre')}
              />
              {renderError('nombre')}
            </div>

            <div className="form-group">
              <label>{t('Apellidos *')}</label>
              <input
                type="text"
                name="apellidos"
                value={formData.apellidos}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass('apellidos')}
              />
              {renderError('apellidos')}
            </div>
          </div>

          <div className="form-group">
            <label>{t('Dirección')}</label>
            <input
              type="text"
              name="direccion"
              value={formData.direccion}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass('direccion')}
            />
            {renderError('direccion')}
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-cancelar" onClick={onClose}>
              {t('Cancelar')}
            </button>
            <button
              type="submit"
              className="btn-guardar"
              disabled={!isFormValid}
              style={{
                opacity: isFormValid ? 1 : 0.5,
                cursor: isFormValid ? 'pointer' : 'not-allowed',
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
