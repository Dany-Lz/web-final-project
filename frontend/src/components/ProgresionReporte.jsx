import { useCallback, useEffect, useState } from 'react';
import { Activity } from 'lucide-react';
import { obtenerAtletas } from '../api/atletaApi';
import { obtenerProgresion } from '../api/reporteApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import {
  formatearFecha,
  formatearPuesto,
  formatearValor,
  formatearVariacion,
} from '../utils/formatoReportes';
import { generarPdfProgresion } from '../utils/pdfReportes';
import BotonDescargaPdf from './BotonDescargaPdf';
import EstadoVacio from './EstadoVacio';
import SelectorBuscable from './SelectorBuscable';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ERROR =
  'No se pudo cargar la progresión. Verifique que el servidor esté encendido.';
const MENSAJE_ERROR_TIPOS = 'No se pudieron cargar los tipos de prueba.';
const MENSAJE_SIN_SELECCION =
  'Seleccione un atleta y una prueba para ver la progresión.';
const MENSAJE_SIN_TIPOS = 'No hay tipos de prueba disponibles.';
const MENSAJE_VACIO =
  'No hay marcas registradas para este atleta y prueba.';

const nombreCompleto = (atleta) =>
  [atleta?.nombre, atleta?.apellidos].filter(Boolean).join(' ').trim();

export default function ProgresionReporte() {
  const { t } = useI18n();
  const [tipos, setTipos] = useState([]);
  const [cargandoTipos, setCargandoTipos] = useState(true);
  const [errorTipos, setErrorTipos] = useState('');
  const [intentoTipos, setIntentoTipos] = useState(0);

  const [atleta, setAtleta] = useState(null);
  const [idTipoPrueba, setIdTipoPrueba] = useState('');
  const [progresion, setProgresion] = useState(null);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState('');
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    let activo = true;
    const controller = new AbortController();

    const cargarTipos = async () => {
      setCargandoTipos(true);
      setErrorTipos('');

      try {
        const datos = await obtenerTiposPrueba({ signal: controller.signal });
        if (!activo) return;
        setTipos(Array.isArray(datos) ? datos : []);
      } catch (err) {
        if (!activo || err?.name === 'AbortError') return;
        setTipos([]);
        setErrorTipos(MENSAJE_ERROR_TIPOS);
      } finally {
        if (activo) setCargandoTipos(false);
      }
    };

    cargarTipos();

    return () => {
      activo = false;
      controller.abort();
    };
  }, [intentoTipos]);

  useEffect(() => {
    if (!atleta || !idTipoPrueba) return undefined;

    const controller = new AbortController();

    const cargar = async () => {
      setCargando(true);
      setError('');

      try {
        const datos = await obtenerProgresion({
          idAtleta: atleta.numId,
          idTipoPrueba,
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        setProgresion(datos ?? null);
      } catch (err) {
        if (err?.name === 'AbortError' || controller.signal.aborted) return;
        setProgresion(null);
        setError(MENSAJE_ERROR);
      } finally {
        if (!controller.signal.aborted) setCargando(false);
      }
    };

    cargar();

    return () => controller.abort();
  }, [atleta, idTipoPrueba, intento]);

  const buscarAtletas = useCallback(
    ({ busqueda, signal }) =>
      obtenerAtletas({ busqueda, page: 0, size: 8, signal }),
    [],
  );

  const seleccionarAtleta = (valor) => {
    setAtleta(valor);
    setProgresion(null);
    setError('');
    setCargando(false);
  };

  const cambiarTipoPrueba = (e) => {
    setIdTipoPrueba(e.target.value);
    setProgresion(null);
    setError('');
    setCargando(false);
  };

  const sinTipos = !cargandoTipos && !errorTipos && tipos.length === 0;
  const marcas = progresion?.marcas ?? [];
  const sinDatos = !atleta
    || !idTipoPrueba
    || cargando
    || Boolean(error)
    || sinTipos
    || marcas.length === 0;

  return (
    <div>
      <div className="reportes-toolbar reportes-toolbar--progresion">
        <div className="reportes-filtro">
          <label htmlFor="progresion-atleta">{t('Atleta')}</label>
          <SelectorBuscable
            id="progresion-atleta"
            ariaLabel={t('Buscar atleta')}
            placeholder={t('Buscar atleta por nombre, apellidos o CI...')}
            buscar={buscarAtletas}
            obtenerClave={(item) => item.numId}
            obtenerEtiqueta={(item) =>
              `${nombreCompleto(item)} — ${item.numId}`
            }
            mensajeCargando={t('Cargando atletas...')}
            mensajeError={t('No se pudieron cargar los atletas.')}
            mensajeVacio={t('No hay atletas disponibles.')}
            mensajeSinResultados={t('No se encontraron atletas.')}
            onSeleccion={seleccionarAtleta}
          />
        </div>

        <div className="reportes-filtro">
          <label htmlFor="progresion-tipo">{t('Tipo de prueba')}</label>
          <select
            id="progresion-tipo"
            value={idTipoPrueba}
            onChange={cambiarTipoPrueba}
            disabled={cargandoTipos || Boolean(errorTipos) || sinTipos}
          >
            <option value="">{t('Seleccione una prueba')}</option>
            {tipos.map((tipo) => (
              <option key={tipo.idTipoPrueba} value={tipo.idTipoPrueba}>
                {`${tipo.nombre} (${tipo.unidadMedida})`}
              </option>
            ))}
          </select>
        </div>

        <BotonDescargaPdf
          deshabilitado={sinDatos}
          alGenerar={() => generarPdfProgresion({ progresion })}
        />
      </div>

      {cargandoTipos && (
        <span className="reportes-estado">
          {t('Cargando tipos de prueba...')}
        </span>
      )}

      {!cargandoTipos && errorTipos && (
        <div className="reportes-error" role="alert">
          <span>{t(errorTipos)}</span>
          <button
            type="button"
            className="reportes-reintentar"
            onClick={() => setIntentoTipos((prev) => prev + 1)}
          >
            {t('Reintentar')}
          </button>
        </div>
      )}

      {sinTipos ? (
        <EstadoVacio icono={Activity} mensaje={MENSAJE_SIN_TIPOS} />
      ) : cargandoTipos || errorTipos ? null : !atleta || !idTipoPrueba ? (
        <EstadoVacio icono={Activity} mensaje={MENSAJE_SIN_SELECCION} />
      ) : cargando ? (
        <span className="reportes-estado">{t('Cargando reporte...')}</span>
      ) : error ? (
        <div className="reportes-error" role="alert">
          <span>{t(error)}</span>
          <button
            type="button"
            className="reportes-reintentar"
            onClick={() => setIntento((prev) => prev + 1)}
          >
            {t('Reintentar')}
          </button>
        </div>
      ) : marcas.length === 0 ? (
        <EstadoVacio icono={Activity} mensaje={MENSAJE_VACIO} />
      ) : (
        <div className="reportes-tabla-wrapper">
          <table className="reportes-tabla">
            <thead>
              <tr>
                <th>{t('Fecha de competencia')}</th>
                <th>{t('Competencia')}</th>
                <th>{t('Valor')}</th>
                <th>{t('Unidad')}</th>
                <th>{t('Puesto')}</th>
                <th>{t('Variación')}</th>
                <th>{t('Tendencia')}</th>
              </tr>
            </thead>
            <tbody>
              {marcas.map((marca) => (
                <tr key={marca.idMarca}>
                  <td>{formatearFecha(marca.fechaInicioComp)}</td>
                  <td>{marca.nombreComp}</td>
                  <td>{formatearValor(marca.valorMarca)}</td>
                  <td>{progresion?.unidadMedida || '—'}</td>
                  <td>{formatearPuesto(marca.puesto)}</td>
                  <td>{formatearVariacion(marca.variacion)}</td>
                  <td>{t(marca.tendencia)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
