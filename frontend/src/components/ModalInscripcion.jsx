import { useCallback, useEffect, useState } from 'react';
import Swal from 'sweetalert2';
import './ModalAtleta.css';
import { obtenerAtletas } from '../api/atletaApi';
import {
  obtenerCompetencia,
  obtenerCompetencias,
} from '../api/competenciaApi';
import { obtenerTodosLosEntrenadores } from '../api/entrenadorApi';
import { guardarInscripcion } from '../api/inscripcionApi';
import {
  RESULTADO_PARTICIPANTE,
  esProgramada,
  normalizarInscripcion,
  puedeRegistrarFechaFin,
  resultadosPermitidos,
  validarCampo,
  validarFormulario,
} from '../utils/validacionesInscripcion';
import SelectorBuscable from './SelectorBuscable';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ATLETAS = 'No se pudieron cargar los atletas.';
const MENSAJE_COMPETENCIAS = 'No se pudieron cargar las competencias.';
const MENSAJE_ENTRENADORES = 'No se pudieron cargar los entrenadores.';

const formatFecha = (fecha) => {
  if (!fecha) return '—';
  const [anio, mes, dia] = fecha.split('-');
  return `${dia}/${mes}/${anio}`;
};

const construirEstadoInicial = (inscripcionEditar) => ({
  idAtleta: inscripcionEditar?.idAtleta || '',
  idComp: inscripcionEditar?.idComp || '',
  fechaInicioInsc: inscripcionEditar?.fechaInicioInsc || '',
  fechaFinReal: inscripcionEditar?.fechaFinReal || '',
  resultado: inscripcionEditar?.resultado || RESULTADO_PARTICIPANTE,
  cantMedallas: inscripcionEditar?.cantMedallas ?? 0,
  ciEntrenador: inscripcionEditar?.ciEntrenador || '',
});

const nombreCompleto = (persona) =>
  [persona?.nombre, persona?.apellidos].filter(Boolean).join(' ').trim();

const campoDeMensaje = (mensaje) => {
  if (/^El atleta/i.test(mensaje)) return 'idAtleta';
  if (/^La competencia/i.test(mensaje) || /^Solo se pueden inscribir/i.test(mensaje)) {
    return 'idComp';
  }
  if (/^La fecha de inicio/i.test(mensaje)) return 'fechaInicioInsc';
  if (/^La fecha de fin/i.test(mensaje) || /^No se puede registrar fecha de fin/i.test(mensaje)) {
    return 'fechaFinReal';
  }
  if (/^El resultado/i.test(mensaje) || /^Para asignar resultado/i.test(mensaje)) {
    return 'resultado';
  }
  if (/^La cantidad de medallas/i.test(mensaje)) return 'cantMedallas';
  if (/^El entrenador/i.test(mensaje)) return 'ciEntrenador';
  if (/^Ya existe una inscripción/i.test(mensaje)) return 'idComp';
  return '';
};

export default function ModalInscripcion({
  isOpen,
  onClose,
  inscripcionEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(inscripcionEditar);

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(inscripcionEditar),
  );
  const [touched, setTouched] = useState({});
  const [erroresServidor, setErroresServidor] = useState({});
  const [guardando, setGuardando] = useState(false);

  const [competenciaSeleccionada, setCompetenciaSeleccionada] =
    useState(null);
  const [detalleCompetencia, setDetalleCompetencia] = useState(null);
  const [cargandoCompetencias, setCargandoCompetencias] = useState(false);
  const [errorCompetencias, setErrorCompetencias] = useState('');
  const [intentoCompetencias, setIntentoCompetencias] = useState(0);

  const [entrenadores, setEntrenadores] = useState([]);
  const [cargandoEntrenadores, setCargandoEntrenadores] = useState(true);
  const [errorEntrenadores, setErrorEntrenadores] = useState('');
  const [intentoEntrenadores, setIntentoEntrenadores] = useState(0);

  const buscarAtletas = useCallback(
    ({ busqueda, signal }) =>
      obtenerAtletas({ busqueda, page: 0, size: 8, signal }),
    [],
  );

  const buscarCompetencias = useCallback(
    ({ busqueda, signal }) =>
      obtenerCompetencias({
        busqueda,
        estado: 'Programada',
        page: 0,
        size: 8,
        signal,
      }),
    [],
  );

  useEffect(() => {
    if (!isOpen || !esEdicion) return undefined;

    let activo = true;

    const cargarCompetencia = async () => {
      setCargandoCompetencias(true);
      setErrorCompetencias('');

      try {
        const detalle = await obtenerCompetencia(inscripcionEditar?.idComp);
        if (!activo) return;
        setDetalleCompetencia(detalle ?? null);
      } catch {
        if (!activo) return;
        setDetalleCompetencia(null);
        setErrorCompetencias(MENSAJE_COMPETENCIAS);
      } finally {
        if (activo) setCargandoCompetencias(false);
      }
    };

    cargarCompetencia();

    return () => {
      activo = false;
    };
  }, [isOpen, esEdicion, inscripcionEditar?.idComp, intentoCompetencias]);

  useEffect(() => {
    if (!isOpen) return undefined;

    let activo = true;

    const cargarEntrenadores = async () => {
      setCargandoEntrenadores(true);
      setErrorEntrenadores('');

      try {
        const datos = await obtenerTodosLosEntrenadores();
        if (!activo) return;
        setEntrenadores(Array.isArray(datos) ? datos : []);
      } catch {
        if (!activo) return;
        setEntrenadores([]);
        setErrorEntrenadores(MENSAJE_ENTRENADORES);
      } finally {
        if (activo) setCargandoEntrenadores(false);
      }
    };

    cargarEntrenadores();

    return () => {
      activo = false;
    };
  }, [isOpen, intentoEntrenadores]);

  if (!isOpen) return null;

  const competenciaActual = esEdicion
    ? detalleCompetencia
    : competenciaSeleccionada;

  const estadoComp =
    competenciaActual?.estado ??
    (esEdicion ? inscripcionEditar?.estadoComp : '') ??
    '';

  const opcionesResultado = resultadosPermitidos(estadoComp);
  if (
    formData.resultado &&
    !opcionesResultado.includes(formData.resultado)
  ) {
    opcionesResultado.push(formData.resultado);
  }

  const fechaFinHabilitada =
    Boolean(competenciaActual) && puedeRegistrarFechaFin(estadoComp);
  const minFechaInicio = competenciaActual?.fechaInicio || undefined;
  const maxFechaInicio = competenciaActual?.fechaFin || undefined;
  const resultadoBloqueado = !esEdicion || esProgramada(estadoComp);

  const getFieldError = (name, value) => {
    const error = validarCampo(name, value, {
      competencia: competenciaActual,
      fechaInicioInsc: formData.fechaInicioInsc,
      fechaFinReal: formData.fechaFinReal,
    });
    return error || erroresServidor[name] || '';
  };

  const resultadoValidacion = validarFormulario(formData, {
    competencia: competenciaActual,
  });
  const errores = { ...resultadoValidacion.errores, ...erroresServidor };

  const catalogoCompetenciasListo = esEdicion
    ? !cargandoCompetencias && !errorCompetencias
    : true;
  const catalogoEntrenadoresListo =
    !cargandoEntrenadores && !errorEntrenadores;

  const isFormValid =
    Object.keys(errores).length === 0 &&
    !guardando &&
    catalogoCompetenciasListo &&
    catalogoEntrenadoresListo &&
    Boolean(competenciaActual) &&
    Boolean(formData.idAtleta);

  const handleSeleccionAtleta = (atleta) => {
    if (erroresServidor.idAtleta) {
      setErroresServidor((prev) => ({ ...prev, idAtleta: '' }));
    }
    setFormData((prev) => ({
      ...prev,
      idAtleta: atleta?.numId ?? '',
    }));
  };

  const handleSeleccionCompetencia = (competencia) => {
    if (erroresServidor.idComp) {
      setErroresServidor((prev) => ({ ...prev, idComp: '' }));
    }

    setCompetenciaSeleccionada(competencia);

    if (!competencia) {
      setFormData((prev) => ({
        ...prev,
        idComp: '',
        fechaInicioInsc: '',
        fechaFinReal: '',
        resultado: RESULTADO_PARTICIPANTE,
      }));
      return;
    }

    const programada = esProgramada(competencia.estado);
    setFormData((prev) => ({
      ...prev,
      idComp: competencia.id,
      fechaInicioInsc: competencia.fechaInicio || '',
      fechaFinReal: programada ? '' : prev.fechaFinReal,
      resultado: programada ? RESULTADO_PARTICIPANTE : prev.resultado,
    }));
  };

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
      setTouched((prev) =>
        Object.keys(formData).reduce(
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

    const normalizado = normalizarInscripcion(formData);
    const payload = esEdicion
      ? {
          ...normalizado,
          idAtleta: inscripcionEditar.idAtleta,
          idComp: inscripcionEditar.idComp,
        }
      : normalizado;

    setGuardando(true);

    try {
      await guardarInscripcion(payload, esEdicion);
      await Swal.fire(
        t('¡Éxito!'),
        t(`Inscripción ${esEdicion ? 'actualizada' : 'creada'} correctamente.`),
        'success',
      );
      onGuardado?.();
      onClose?.();
    } catch (error) {
      const mensaje =
        error?.message || 'Ocurrió un error inesperado en el servidor.';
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

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t(esEdicion ? 'Editar Inscripción' : 'Nueva Inscripción')}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          {esEdicion && (
            <p className="modal-info">
              {t('El atleta y la competencia no se pueden modificar.')}
            </p>
          )}

          <div className="form-group">
            <label htmlFor="inscripcion-atleta">{t('Atleta *')}</label>
            {esEdicion ? (
              <input
                id="inscripcion-atleta"
                type="text"
                name="idAtleta"
                value={`${inscripcionEditar?.nombreAtleta ?? ''} (${inscripcionEditar?.idAtleta ?? ''})`}
                disabled
              />
            ) : (
              <SelectorBuscable
                id="inscripcion-atleta"
                ariaLabel={t('Buscar atleta')}
                placeholder={t('Buscar atleta por nombre, apellidos o CI...')}
                buscar={buscarAtletas}
                obtenerClave={(atleta) => atleta.numId}
                obtenerEtiqueta={(atleta) =>
                  `${nombreCompleto(atleta)} — ${atleta.numId}`
                }
                mensajeCargando={t('Cargando atletas...')}
                mensajeError={t(MENSAJE_ATLETAS)}
                mensajeVacio={t('No hay atletas disponibles.')}
                mensajeSinResultados={t('No se encontraron atletas.')}
                onSeleccion={handleSeleccionAtleta}
                onBlur={() =>
                  setTouched((prev) => ({ ...prev, idAtleta: true }))
                }
                className={inputClass('idAtleta')}
              />
            )}
            {renderError('idAtleta')}
          </div>

          <div className="form-group">
            <label htmlFor="inscripcion-competencia">
              {t('Competencia *')}
            </label>
            {esEdicion ? (
              <input
                id="inscripcion-competencia"
                type="text"
                name="idComp"
                value={`${inscripcionEditar?.nombreComp ?? ''} (${t(estadoComp)})`}
                disabled
              />
            ) : (
              <SelectorBuscable
                id="inscripcion-competencia"
                ariaLabel={t('Buscar competencia')}
                placeholder={t('Buscar competencia programada...')}
                buscar={buscarCompetencias}
                obtenerClave={(competencia) => competencia.id}
                obtenerEtiqueta={(competencia) =>
                  `${competencia.nombre} (${formatFecha(
                    competencia.fechaInicio,
                  )} – ${formatFecha(competencia.fechaFin)})`
                }
                mensajeCargando={t('Cargando competencias...')}
                mensajeError={t(MENSAJE_COMPETENCIAS)}
                mensajeVacio={t('No hay competencias programadas.')}
                mensajeSinResultados={t(
                  'No se encontraron competencias programadas.',
                )}
                onSeleccion={handleSeleccionCompetencia}
                onBlur={() =>
                  setTouched((prev) => ({ ...prev, idComp: true }))
                }
                className={inputClass('idComp')}
              />
            )}
            {renderError('idComp')}
            {esEdicion && cargandoCompetencias && (
              <span className="input-error-text">
                {t('Cargando competencias...')}
              </span>
            )}
            {esEdicion && errorCompetencias && (
              <div>
                <span className="input-error-text">
                  {t(errorCompetencias)}
                </span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoCompetencias((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="inscripcion-fecha-inicio">
                {t('Fecha de inicio *')}
              </label>
              <input
                id="inscripcion-fecha-inicio"
                type="date"
                name="fechaInicioInsc"
                value={formData.fechaInicioInsc}
                onChange={handleChange}
                onBlur={handleBlur}
                min={minFechaInicio}
                max={maxFechaInicio}
                disabled={!competenciaActual}
                className={inputClass('fechaInicioInsc')}
              />
              {renderError('fechaInicioInsc')}
            </div>

            <div className="form-group">
              <label htmlFor="inscripcion-fecha-fin">
                {t('Fecha de fin real')}
              </label>
              <input
                id="inscripcion-fecha-fin"
                type="date"
                name="fechaFinReal"
                value={formData.fechaFinReal}
                onChange={handleChange}
                onBlur={handleBlur}
                min={formData.fechaInicioInsc || minFechaInicio}
                max={maxFechaInicio}
                disabled={!fechaFinHabilitada}
                className={inputClass('fechaFinReal')}
              />
              {renderError('fechaFinReal')}
            </div>
          </div>

          <div className="form-row">
            <div className="form-group">
              <label htmlFor="inscripcion-resultado">
                {t('Resultado *')}
              </label>
              {resultadoBloqueado ? (
                <input
                  id="inscripcion-resultado"
                  type="text"
                  name="resultado"
                  value={t(formData.resultado)}
                  disabled
                />
              ) : (
                <select
                  id="inscripcion-resultado"
                  name="resultado"
                  value={formData.resultado}
                  onChange={handleChange}
                  onBlur={handleBlur}
                  className={inputClass('resultado')}
                >
                  {opcionesResultado.map((valor) => (
                    <option key={valor} value={valor}>
                      {t(valor)}
                    </option>
                  ))}
                </select>
              )}
              {renderError('resultado')}
            </div>

            <div className="form-group">
              <label htmlFor="inscripcion-medallas">{t('Medallas *')}</label>
              <input
                id="inscripcion-medallas"
                type="number"
                name="cantMedallas"
                min="0"
                step="1"
                value={formData.cantMedallas}
                onChange={handleChange}
                onBlur={handleBlur}
                disabled={resultadoBloqueado}
                className={inputClass('cantMedallas')}
              />
              {renderError('cantMedallas')}
            </div>
          </div>

          {resultadoBloqueado && (
            <span className="modal-ayuda">
              {esEdicion
                ? t(
                    'Resultado y medallas se habilitan después de iniciada la competencia.',
                  )
                : t(
                    'Resultado y medallas se registran al finalizar la competencia.',
                  )}
            </span>
          )}

          <div className="form-group">
            <label htmlFor="inscripcion-entrenador">{t('Entrenador')}</label>
            <select
              id="inscripcion-entrenador"
              name="ciEntrenador"
              value={formData.ciEntrenador}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={
                cargandoEntrenadores ||
                Boolean(errorEntrenadores)
              }
              className={inputClass('ciEntrenador')}
            >
              <option value="">{t('Sin entrenador')}</option>
              {entrenadores.map((entrenador) => (
                <option key={entrenador.ci} value={entrenador.ci}>
                  {nombreCompleto(entrenador)} — {entrenador.ci}
                </option>
              ))}
            </select>
            {renderError('ciEntrenador')}
            {cargandoEntrenadores && (
              <span className="input-error-text">
                {t('Cargando entrenadores...')}
              </span>
            )}
            {errorEntrenadores && (
              <div>
                <span className="input-error-text">
                  {t(errorEntrenadores)}
                </span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoEntrenadores((prev) => prev + 1)}
                >
                  {t('Reintentar')}
                </button>
              </div>
            )}
            {!cargandoEntrenadores &&
              !errorEntrenadores &&
              entrenadores.length === 0 && (
                <span className="input-error-text">
                  {t('No hay entrenadores disponibles.')}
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
