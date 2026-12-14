import { useEffect, useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { obtenerCompetencia } from '../api/competenciaApi';
import { guardarMarca } from '../api/marcaApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import {
  normalizarMarca,
  validarCampo,
  validarFormulario,
} from '../utils/validacionesMarca';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_TIPOS = 'No se pudieron cargar los tipos de prueba.';
const MENSAJE_COMPETENCIAS = 'No se pudieron cargar las competencias.';
const MENSAJE_TIPO_OBLIGATORIO = 'El tipo de prueba es obligatorio.';
const MENSAJE_INESPERADO = 'Ocurrió un error inesperado en el servidor.';

const formatearValorEntrada = (valor) => {
  if (valor === null || valor === undefined || valor === '') return '';
  const numero = Number(valor);
  if (!Number.isFinite(numero)) return String(valor);
  return numero.toFixed(2).replace('.', ',');
};

const construirEstadoInicial = (marcaEditar) => ({
  idTipoPrueba:
    marcaEditar?.idTipoPrueba === null ||
    marcaEditar?.idTipoPrueba === undefined
      ? ''
      : String(marcaEditar.idTipoPrueba),
  valorMarca: formatearValorEntrada(marcaEditar?.valorMarca),
  puesto:
    marcaEditar?.puesto === null || marcaEditar?.puesto === undefined
      ? ''
      : String(marcaEditar.puesto),
  fechaRegMarca: marcaEditar?.fechaRegMarca || '',
});

const nombreAtleta = (marca) =>
  [marca?.nombreAtleta, marca?.apellidosAtleta]
    .filter(Boolean)
    .join(' ')
    .trim();

const campoDeMensaje = (mensaje) => {
  if (/^El valor de la marca/i.test(mensaje)) return 'valorMarca';
  if (/^El puesto/i.test(mensaje)) return 'puesto';
  if (/^La fecha de registro/i.test(mensaje)) return 'fechaRegMarca';
  if (/^El tipo de prueba/i.test(mensaje) || /^Ya existe una marca/i.test(mensaje)) {
    return 'idTipoPrueba';
  }
  return '';
};

export default function ModalMarca({
  isOpen,
  onClose,
  inscripcion,
  marcaEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(marcaEditar);
  const idCompFijo = marcaEditar?.idComp ?? inscripcion?.idComp ?? '';
  const idAtletaFijo = marcaEditar?.idAtleta ?? inscripcion?.idAtleta ?? '';
  const nombreAtletaFijo = esEdicion
    ? nombreAtleta(marcaEditar)
    : inscripcion?.nombreAtleta ?? '';
  const ciAtletaFija = esEdicion
    ? marcaEditar?.ciAtleta ?? marcaEditar?.idAtleta ?? ''
    : inscripcion?.idAtleta ?? '';
  const nombreCompFijo =
    marcaEditar?.nombreComp ?? inscripcion?.nombreComp ?? '';
  const estadoCompFijo =
    marcaEditar?.estadoComp ?? inscripcion?.estadoComp ?? '';

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(marcaEditar),
  );
  const [touched, setTouched] = useState({});
  const [erroresServidor, setErroresServidor] = useState({});
  const [guardando, setGuardando] = useState(false);

  const [tipos, setTipos] = useState([]);
  const [cargandoTipos, setCargandoTipos] = useState(!esEdicion);
  const [errorTipos, setErrorTipos] = useState('');
  const [intentoTipos, setIntentoTipos] = useState(0);

  const [competencia, setCompetencia] = useState(null);
  const [cargandoCompetencia, setCargandoCompetencia] = useState(
    Boolean(idCompFijo),
  );
  const [errorCompetencia, setErrorCompetencia] = useState('');
  const [intentoCompetencia, setIntentoCompetencia] = useState(0);

  useEffect(() => {
    if (!isOpen || esEdicion) return undefined;

    let activo = true;

    const cargarTipos = async () => {
      setCargandoTipos(true);
      setErrorTipos('');

      try {
        const datos = await obtenerTiposPrueba();
        if (!activo) return;
        setTipos(Array.isArray(datos) ? datos : []);
      } catch {
        if (!activo) return;
        setTipos([]);
        setErrorTipos(MENSAJE_TIPOS);
      } finally {
        if (activo) setCargandoTipos(false);
      }
    };

    cargarTipos();

    return () => {
      activo = false;
    };
  }, [isOpen, esEdicion, intentoTipos]);

  useEffect(() => {
    if (!isOpen || !idCompFijo) return undefined;

    let activo = true;

    const cargarCompetencia = async () => {
      setCargandoCompetencia(true);
      setErrorCompetencia('');

      try {
        const detalle = await obtenerCompetencia(idCompFijo);
        if (!activo) return;
        setCompetencia(detalle ?? null);
      } catch {
        if (!activo) return;
        setCompetencia(null);
        setErrorCompetencia(MENSAJE_COMPETENCIAS);
      } finally {
        if (activo) setCargandoCompetencia(false);
      }
    };

    cargarCompetencia();

    return () => {
      activo = false;
    };
  }, [isOpen, idCompFijo, intentoCompetencia]);

  if (!isOpen) return null;

  const nombreComp =
    nombreCompFijo || competencia?.nombre || '';
  const estadoComp =
    estadoCompFijo || competencia?.estado || '';
  const unidadSeleccionada = esEdicion
    ? marcaEditar?.unidadMedida ?? ''
    : tipos.find(
        (tipo) => String(tipo.idTipoPrueba) === String(formData.idTipoPrueba),
      )?.unidadMedida ?? '';

  const getFieldError = (name, value) => {
    const error = validarCampo(name, value, {
      competencia,
      fechaHeredada: marcaEditar?.fechaRegMarca,
    });
    return error || erroresServidor[name] || '';
  };

  const resultadoValidacion = validarFormulario(formData, {
    competencia,
    fechaHeredada: marcaEditar?.fechaRegMarca,
  });

  const errorTipo = !formData.idTipoPrueba ? MENSAJE_TIPO_OBLIGATORIO : '';

  const errores = { ...resultadoValidacion.errores };
  if (errorTipo) errores.idTipoPrueba = errorTipo;
  Object.entries(erroresServidor).forEach(([campo, mensaje]) => {
    if (mensaje) errores[campo] = mensaje;
  });

  const tiposListos = esEdicion
    ? true
    : !cargandoTipos && !errorTipos && tipos.length > 0;
  const competenciaLista =
    !cargandoCompetencia && !errorCompetencia && Boolean(competencia);

  const isFormValid =
    Object.keys(errores).length === 0 &&
    !guardando &&
    tiposListos &&
    competenciaLista &&
    Boolean(formData.idTipoPrueba);

  const handleChange = (e) => {
    const { name, value } = e.target;

    if (erroresServidor[name]) {
      setErroresServidor((prev) => {
        const copia = { ...prev };
        delete copia[name];
        return copia;
      });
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
      setTouched((prev) =>
        ['idTipoPrueba', 'valorMarca', 'puesto', 'fechaRegMarca'].reduce(
          (acc, campo) => ({ ...acc, [campo]: true }),
          prev,
        ),
      );
      return Swal.fire(
        t('Atención'),
        t('Por favor, corrija los errores en rojo antes de guardar.'),
        'warning',
      );
    }

    const normalizado = normalizarMarca({
      ...formData,
      idMarca: esEdicion ? marcaEditar?.idMarca : null,
      idAtleta: idAtletaFijo,
      idComp: idCompFijo,
    });

    setGuardando(true);

    try {
      await guardarMarca(normalizado, esEdicion);
      await Swal.fire(
        t('¡Éxito!'),
        t(`Marca ${esEdicion ? 'actualizada' : 'creada'} correctamente.`),
        'success',
      );
      onGuardado?.();
      onClose?.();
    } catch (error) {
      const mensaje = error?.message || MENSAJE_INESPERADO;
      if (ubicarErrorServidor(mensaje)) return;
      await Swal.fire(t('Error del Servidor'), t(mensaje), 'error');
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

  const errorTipoVisible =
    (touched.idTipoPrueba && errorTipo) ||
    erroresServidor.idTipoPrueba ||
    '';

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t(esEdicion ? 'Editar Marca' : 'Nueva Marca')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label htmlFor="marca-atleta">{t('Atleta')}</label>
            <input
              id="marca-atleta"
              type="text"
              value={`${nombreAtletaFijo} (${ciAtletaFija})`}
              disabled
            />
          </div>

          <div className="form-group">
            <label htmlFor="marca-competencia">{t('Competencia')}</label>
            <input
              id="marca-competencia"
              type="text"
              value={`${nombreComp} (${t(estadoComp)})`}
              disabled
            />
            {cargandoCompetencia && (
              <span className="input-error-text">
                {t('Cargando competencias...')}
              </span>
            )}
            {errorCompetencia && (
              <div>
                <span className="input-error-text">
                  {t(errorCompetencia)}
                </span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoCompetencia((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
          </div>

          <div className="form-group">
            <label htmlFor="marca-tipo">{t('Tipo de prueba *')}</label>
            {esEdicion ? (
              <input
                id="marca-tipo"
                type="text"
                value={`${marcaEditar?.nombreTipoPrueba ?? ''} (${marcaEditar?.unidadMedida ?? ''})`}
                disabled
              />
            ) : (
              <select
                id="marca-tipo"
                name="idTipoPrueba"
                value={formData.idTipoPrueba}
                onChange={handleChange}
                onBlur={handleBlur}
                disabled={
                  cargandoTipos || Boolean(errorTipos) || tipos.length === 0
                }
                className={errorTipoVisible ? 'input-with-error' : ''}
              >
                <option value="">{t('Seleccione un tipo de prueba')}</option>
                {tipos.map((tipo) => (
                  <option key={tipo.idTipoPrueba} value={tipo.idTipoPrueba}>
                    {tipo.nombre} ({tipo.unidadMedida})
                  </option>
                ))}
              </select>
            )}
            {errorTipoVisible && (
              <span className="input-error-text">{t(errorTipoVisible)}</span>
            )}
            {!esEdicion && cargandoTipos && (
              <span className="input-error-text">
                {t('Cargando tipos de prueba...')}
              </span>
            )}
            {!esEdicion && errorTipos && (
              <div>
                <span className="input-error-text">{t(errorTipos)}</span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoTipos((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
            {!esEdicion &&
              !cargandoTipos &&
              !errorTipos &&
              tipos.length === 0 && (
                <span className="input-error-text">
                  {t('No hay tipos de prueba disponibles.')}
                </span>
              )}
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="marca-valor">{t('Valor *')}</label>
              <input
                id="marca-valor"
                type="text"
                inputMode="decimal"
                name="valorMarca"
                placeholder={t('Ej: 12,50')}
                value={formData.valorMarca}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass('valorMarca')}
              />
              {renderError('valorMarca')}
              {unidadSeleccionada && (
                <span className="modal-ayuda">
                  {t('Unidad: {unidad}', { unidad: unidadSeleccionada })}
                </span>
              )}
            </div>

            <div className="form-group">
              <label htmlFor="marca-puesto">{t('Puesto *')}</label>
              <input
                id="marca-puesto"
                type="number"
                min="1"
                max="999"
                step="1"
                name="puesto"
                value={formData.puesto}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass('puesto')}
              />
              {renderError('puesto')}
            </div>
          </div>

          <div className="form-group">
            <label htmlFor="marca-fecha">{t('Fecha de registro')}</label>
            <input
              id="marca-fecha"
              type="date"
              name="fechaRegMarca"
              value={formData.fechaRegMarca}
              onChange={handleChange}
              onBlur={handleBlur}
              min={competencia?.fechaInicio || undefined}
              max={competencia?.fechaFin || undefined}
              className={inputClass('fechaRegMarca')}
            />
            {renderError('fechaRegMarca')}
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
