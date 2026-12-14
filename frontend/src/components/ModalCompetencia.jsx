import { useEffect, useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { obtenerTodasLasSedes } from '../api/sedeApi';
import { guardarCompetencia } from '../api/competenciaApi';
import {
  ESTADO_PROGRAMADA,
  normalizarCompetencia,
  validarCampo,
  validarFormulario,
} from '../utils/validacionesCompetencia';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ERROR_SEDES = 'No se pudieron cargar las sedes.';
const MENSAJE_BLOQUEO =
  'Solo se pueden modificar la sede y las fechas mientras la competencia está "Programada".';

const construirEstadoInicial = (competenciaEditar) => ({
  nombre: competenciaEditar?.nombre || '',
  fechaInicio: competenciaEditar?.fechaInicio || '',
  fechaFin: competenciaEditar?.fechaFin || '',
  idSede: competenciaEditar?.idSede || '',
});

const campoDeMensaje = (mensaje) => {
  if (/^El nombre de la competencia/i.test(mensaje)) return 'nombre';
  if (/^La fecha de inicio/i.test(mensaje)) return 'fechaInicio';
  if (/^La fecha de fin/i.test(mensaje)) return 'fechaFin';
  if (/^La sede/i.test(mensaje)) return 'idSede';
  return '';
};

export default function ModalCompetencia({
  isOpen,
  onClose,
  competenciaEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(competenciaEditar);
  const estado = competenciaEditar?.estado ?? '';
  const soloNombre = esEdicion && estado !== ESTADO_PROGRAMADA;

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(competenciaEditar),
  );
  const [touched, setTouched] = useState({});
  const [erroresServidor, setErroresServidor] = useState({});
  const [sedes, setSedes] = useState([]);
  const [cargandoSedes, setCargandoSedes] = useState(true);
  const [errorSedes, setErrorSedes] = useState('');
  const [intentoSedes, setIntentoSedes] = useState(0);
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    if (!isOpen) return undefined;

    let activo = true;

    const cargarSedes = async () => {
      setCargandoSedes(true);
      setErrorSedes('');

      try {
        const data = await obtenerTodasLasSedes();
        if (!activo) return;
        setSedes(Array.isArray(data) ? data : []);
      } catch {
        if (!activo) return;
        setSedes([]);
        setErrorSedes(MENSAJE_ERROR_SEDES);
      } finally {
        if (activo) setCargandoSedes(false);
      }
    };

    cargarSedes();

    return () => {
      activo = false;
    };
  }, [isOpen, intentoSedes]);

  if (!isOpen) return null;

  const getFieldError = (name, value) => {
    if (soloNombre && name !== 'nombre') return '';
    const error = validarCampo(name, value, {
      fechaInicio: formData.fechaInicio,
    });
    return error || erroresServidor[name] || '';
  };

  const resultado = validarFormulario(formData, { esEdicion, estado });
  const errores = { ...resultado.errores, ...erroresServidor };
  const sedesDisponibles =
    soloNombre || (!cargandoSedes && !errorSedes && sedes.length > 0);
  const isFormValid =
    Object.keys(errores).length === 0 && !guardando && sedesDisponibles;

  const handleChange = (e) => {
    const { name, value } = e.target;

    if (erroresServidor[name]) {
      setErroresServidor((prev) => ({ ...prev, [name]: '' }));
    }

    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleBlur = (e) => {
    const { name } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));
  };

  const ubicarErrorServidor = (mensaje) => {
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
      const campos = soloNombre
        ? ['nombre']
        : ['nombre', 'fechaInicio', 'fechaFin', 'idSede'];
      setTouched((prev) =>
        campos.reduce((acc, campo) => ({ ...acc, [campo]: true }), prev),
      );
      return Swal.fire(
        t('Atención'),
        t('Por favor, corrija los errores en rojo antes de guardar.'),
        'warning',
      );
    }

    const normalizado = normalizarCompetencia(formData);
    const datos = soloNombre
      ? { nombre: normalizado.nombre }
      : {
          nombre: normalizado.nombre,
          fechaInicio: normalizado.fechaInicio,
          fechaFin: normalizado.fechaFin,
          idSede: normalizado.idSede,
        };
    const payload = esEdicion
      ? { id: competenciaEditar.id, ...datos }
      : datos;

    setGuardando(true);

    try {
      await guardarCompetencia(payload, esEdicion);
      Swal.fire(
        t('¡Éxito!'),
        t(`Competencia ${esEdicion ? 'actualizada' : 'creada'} correctamente.`),
        'success',
      );
      onGuardado?.();
      onClose?.();
    } catch (error) {
      const mensaje = error?.message || 'Ocurrió un error en el servidor.';
      if (ubicarErrorServidor(mensaje)) return;
      Swal.fire(t('Error del Servidor'), t(mensaje), 'error');
    } finally {
      setGuardando(false);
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
          <h2>{t(esEdicion ? 'Editar Competencia' : 'Nueva Competencia')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          {!esEdicion && (
            <p className="modal-info">
              {t('La competencia se creará como Programada.')}
            </p>
          )}
          {soloNombre && <p className="modal-info">{t(MENSAJE_BLOQUEO)}</p>}

          <div className="form-group">
            <label>{t('Nombre *')}</label>
            <input
              type="text"
              name="nombre"
              value={formData.nombre}
              onChange={handleChange}
              onBlur={handleBlur}
              maxLength={100}
              className={inputClass('nombre')}
            />
            {renderError('nombre')}
          </div>

          <div className="form-row">
            <div className="form-group">
              <label>{t('Fecha de inicio *')}</label>
              <input
                type="date"
                name="fechaInicio"
                value={formData.fechaInicio}
                onChange={handleChange}
                onBlur={handleBlur}
                disabled={soloNombre}
                className={inputClass('fechaInicio')}
              />
              {renderError('fechaInicio')}
            </div>

            <div className="form-group">
              <label>{t('Fecha de fin previsto *')}</label>
              <input
                type="date"
                name="fechaFin"
                value={formData.fechaFin}
                onChange={handleChange}
                onBlur={handleBlur}
                disabled={soloNombre}
                className={inputClass('fechaFin')}
              />
              {renderError('fechaFin')}
            </div>
          </div>

          <div className="form-group">
            <label>{t('Sede *')}</label>
            <select
              name="idSede"
              value={formData.idSede}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={
                soloNombre ||
                cargandoSedes ||
                Boolean(errorSedes) ||
                sedes.length === 0
              }
              className={inputClass('idSede')}
            >
              <option value="">{t('Seleccione una sede')}</option>
              {sedes.map((sede) => (
                <option key={sede.id} value={sede.id}>
                  {sede.nombre}
                  {sede.nombreCiudad ? ` (${sede.nombreCiudad})` : ''}
                </option>
              ))}
            </select>
            {renderError('idSede')}
            {cargandoSedes && (
              <span className="input-error-text">{t('Cargando sedes...')}</span>
            )}
            {errorSedes && (
              <div>
                <span className="input-error-text">{t(errorSedes)}</span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoSedes((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
            {!cargandoSedes && !errorSedes && sedes.length === 0 && (
              <span className="input-error-text">
                {t('No hay sedes disponibles.')}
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
