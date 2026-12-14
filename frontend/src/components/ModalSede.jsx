import { useEffect, useRef, useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { obtenerTodasLasCiudades } from '../api/ciudadApi';
import {
  consultarExistenciaSede,
  consultarUnicidadSede,
  guardarSede,
} from '../api/sedeApi';
import {
  normalizarSede,
  normalizarTexto,
  validarCampo,
  validarFormulario,
} from '../utils/validacionesSede';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ID_EXISTENTE = 'Ya existe una sede con este ID.';
const MENSAJE_NOMBRE_DUPLICADO =
  'Ya existe una sede con ese nombre en la ciudad seleccionada.';
const MENSAJE_ERROR_CIUDADES = 'No se pudieron cargar las ciudades.';

const construirEstadoInicial = (sedeEditar) => ({
  id: sedeEditar?.id || '',
  nombre: sedeEditar?.nombre || '',
  idCiudad: sedeEditar?.idCiudad || sedeEditar?.ciudad?.id || '',
});

export default function ModalSede({
  isOpen,
  onClose,
  sedeEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(sedeEditar);

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(sedeEditar),
  );
  const [touched, setTouched] = useState({});
  const [idExistente, setIdExistente] = useState(false);
  const [nombreDuplicado, setNombreDuplicado] = useState('');
  const [verificandoId, setVerificandoId] = useState(false);
  const [verificandoNombre, setVerificandoNombre] = useState(false);
  const [ciudades, setCiudades] = useState([]);
  const [cargandoCiudades, setCargandoCiudades] = useState(true);
  const [errorCiudades, setErrorCiudades] = useState('');
  const [intentoCiudades, setIntentoCiudades] = useState(0);

  const idActualRef = useRef(formData.id);
  const nombreActualRef = useRef(formData.nombre);
  const ciudadActualRef = useRef(formData.idCiudad);
  const solicitudIdRef = useRef(0);
  const solicitudNombreRef = useRef(0);

  useEffect(() => {
    if (!isOpen) return undefined;

    let activo = true;

    const cargarCiudades = async () => {
      setCargandoCiudades(true);
      setErrorCiudades('');

      try {
        const data = await obtenerTodasLasCiudades();
        if (!activo) return;
        setCiudades(Array.isArray(data) ? data : []);
      } catch {
        if (!activo) return;
        setCiudades([]);
        setErrorCiudades(MENSAJE_ERROR_CIUDADES);
      } finally {
        if (activo) setCargandoCiudades(false);
      }
    };

    cargarCiudades();

    return () => {
      activo = false;
    };
  }, [isOpen, intentoCiudades]);

  if (!isOpen) return null;

  const getFieldError = (name, value) => {
    if (name === 'id') {
      if (esEdicion) return '';
      const error = validarCampo('id', value, { esEdicion });
      if (!error && idExistente) return MENSAJE_ID_EXISTENTE;
      return error;
    }

    if (name === 'nombre') {
      const error = validarCampo('nombre', value);
      return error || nombreDuplicado;
    }

    return validarCampo('idCiudad', value);
  };

  const resultado = validarFormulario(formData, { esEdicion });
  const errores = { ...resultado.errores };
  if (!esEdicion && idExistente && !errores.id) {
    errores.id = MENSAJE_ID_EXISTENTE;
  }
  if (nombreDuplicado && !errores.nombre) {
    errores.nombre = nombreDuplicado;
  }

  const hayPendiente = verificandoId || verificandoNombre;
  const ciudadesDisponibles =
    !cargandoCiudades && !errorCiudades && ciudades.length > 0;
  const isFormValid =
    Object.keys(errores).length === 0 && !hayPendiente && ciudadesDisponibles;

  const verificarExistencia = async (valor) => {
    if (esEdicion) return;
    if (validarCampo('id', valor) !== '') {
      setIdExistente(false);
      return;
    }

    const id = normalizarTexto(valor).toUpperCase();
    const solicitud = solicitudIdRef.current + 1;
    solicitudIdRef.current = solicitud;
    setVerificandoId(true);

    try {
      const existe = await consultarExistenciaSede(id);
      if (solicitud !== solicitudIdRef.current) return;
      setIdExistente(existe);
    } catch {
      if (solicitud === solicitudIdRef.current) setIdExistente(false);
    } finally {
      if (solicitud === solicitudIdRef.current) setVerificandoId(false);
    }
  };

  const verificarUnicidad = async ({
    nombre = nombreActualRef.current,
    idCiudad = ciudadActualRef.current,
  } = {}) => {
    if (
      validarCampo('nombre', nombre) !== '' ||
      validarCampo('idCiudad', idCiudad) !== ''
    ) {
      setNombreDuplicado('');
      return;
    }

    const nombreNormalizado = normalizarSede({ nombre }).nombre;
    const ciudadNormalizada = normalizarTexto(idCiudad).toUpperCase();
    const payload = {
      nombre: nombreNormalizado,
      idCiudad: ciudadNormalizada,
    };
    if (esEdicion) {
      payload.idExcluir = normalizarTexto(
        sedeEditar?.id || formData.id,
      ).toUpperCase();
    }

    const solicitud = solicitudNombreRef.current + 1;
    solicitudNombreRef.current = solicitud;
    setVerificandoNombre(true);

    try {
      const data = await consultarUnicidadSede(payload);
      if (solicitud !== solicitudNombreRef.current) return;
      if (data?.existe) {
        setNombreDuplicado(MENSAJE_NOMBRE_DUPLICADO);
        setTouched((prev) => ({ ...prev, nombre: true }));
      } else {
        setNombreDuplicado('');
      }
    } catch {
      if (solicitud === solicitudNombreRef.current) setNombreDuplicado('');
    } finally {
      if (solicitud === solicitudNombreRef.current) setVerificandoNombre(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    const valor = name === 'id' ? value.toUpperCase() : value;

    if (name === 'id') {
      idActualRef.current = normalizarTexto(valor).toUpperCase();
      solicitudIdRef.current += 1;
      setVerificandoId(false);
      setIdExistente(false);
    }

    if (name === 'nombre') {
      nombreActualRef.current = valor;
      solicitudNombreRef.current += 1;
      setVerificandoNombre(false);
      setNombreDuplicado('');
    }

    if (name === 'idCiudad') {
      ciudadActualRef.current = valor;
      solicitudNombreRef.current += 1;
      setVerificandoNombre(false);
      setNombreDuplicado('');
      setTouched((prev) => ({ ...prev, idCiudad: true }));
    }

    setFormData((prev) => ({ ...prev, [name]: valor }));

    if (name === 'idCiudad' && valor) {
      verificarUnicidad({ idCiudad: valor });
    }
  };

  const handleBlur = (e) => {
    const { name, value } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));

    if (name === 'id') verificarExistencia(value);
    if (name === 'nombre') verificarUnicidad({ nombre: value });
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

    const normalizado = normalizarSede(formData);
    const payload = {
      id: normalizado.id,
      nombre: normalizado.nombre,
      idCiudad: normalizado.idCiudad,
    };

    try {
      await guardarSede(payload, esEdicion);
      Swal.fire(
        t('¡Éxito!'),
        t(`Sede ${esEdicion ? 'actualizada' : 'creada'} correctamente.`),
        'success',
      );
      onGuardado?.();
      onClose?.();
    } catch (error) {
      const mensaje = error?.message || 'Ocurrió un error en el servidor.';
      if (/nombre en la ciudad/i.test(mensaje)) {
        setNombreDuplicado(MENSAJE_NOMBRE_DUPLICADO);
        setTouched((prev) => ({ ...prev, nombre: true }));
        return;
      }
      if (/Ya existe una sede con el ID/i.test(mensaje)) {
        setIdExistente(true);
        setTouched((prev) => ({ ...prev, id: true }));
        return;
      }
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
          <h2>{t(esEdicion ? 'Editar Sede' : 'Nueva Sede')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t('ID de la Sede *')}</label>
            <input
              type="text"
              name="id"
              value={formData.id}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={esEdicion}
              maxLength={5}
              className={inputClass('id')}
            />
            {renderError('id')}
            {!esEdicion && verificandoId && (
              <span className="input-error-text">{t('Verificando ID...')}</span>
            )}
          </div>

          <div className="form-group">
            <label>{t('Nombre de la Sede *')}</label>
            <input
              type="text"
              name="nombre"
              value={formData.nombre}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass('nombre')}
            />
            {renderError('nombre')}
            {verificandoNombre && (
              <span className="input-error-text">{t('Verificando nombre...')}</span>
            )}
          </div>

          <div className="form-group">
            <label>{t('Ciudad *')}</label>
            <select
              name="idCiudad"
              value={formData.idCiudad}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={
                cargandoCiudades ||
                Boolean(errorCiudades) ||
                ciudades.length === 0
              }
              className={inputClass('idCiudad')}
            >
              <option value="">{t('Seleccione una ciudad')}</option>
              {ciudades.map((ciudad) => (
                <option key={ciudad.id} value={ciudad.id}>
                  {ciudad.nombre}
                  {ciudad.nombrePais ? ` (${ciudad.nombrePais})` : ''}
                </option>
              ))}
            </select>
            {renderError('idCiudad')}
            {cargandoCiudades && (
              <span className="input-error-text">
                {t('Cargando ciudades...')}
              </span>
            )}
            {errorCiudades && (
              <div>
                <span className="input-error-text">{t(errorCiudades)}</span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoCiudades((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
            {!cargandoCiudades && !errorCiudades && ciudades.length === 0 && (
              <span className="input-error-text">
                {t('No hay ciudades disponibles.')}
              </span>
            )}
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
