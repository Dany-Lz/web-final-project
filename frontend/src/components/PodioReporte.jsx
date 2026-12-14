import { useEffect, useState } from 'react';
import { Trophy } from 'lucide-react';
import { obtenerPodio } from '../api/reporteApi';
import {
  formatearPuesto,
  formatearValor,
  VALOR_AUSENTE,
} from '../utils/formatoReportes';
import { generarPdfPodio } from '../utils/pdfReportes';
import BotonDescargaPdf from './BotonDescargaPdf';
import EstadoVacio from './EstadoVacio';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ERROR =
  'No se pudo cargar el podio. Verifique que el servidor esté encendido.';
const MENSAJE_SIN_SELECCION = 'Seleccione una competencia para ver el podio.';
const MENSAJE_SIN_COMPETENCIAS = 'No hay competencias disponibles para el podio.';
const MENSAJE_VACIO = 'No hay marcas en el podio para esta competencia.';

const nombreAtleta = (marca) => {
  const nombre = [marca?.nombreAtleta, marca?.apellidosAtleta]
    .filter(Boolean)
    .join(' ')
    .trim();
  return nombre || VALOR_AUSENTE;
};

export default function PodioReporte({
  competencias = [],
  cargandoCompetencias = false,
  errorCompetencias = '',
  onReintentarCompetencias,
}) {
  const { t } = useI18n();
  const [idComp, setIdComp] = useState('');
  const [grupos, setGrupos] = useState([]);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState('');
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    if (!idComp) return undefined;

    const controller = new AbortController();

    const cargar = async () => {
      setCargando(true);
      setError('');

      try {
        const datos = await obtenerPodio({
          idComp,
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        setGrupos(Array.isArray(datos) ? datos : []);
      } catch (err) {
        if (err?.name === 'AbortError' || controller.signal.aborted) return;
        setGrupos([]);
        setError(MENSAJE_ERROR);
      } finally {
        if (!controller.signal.aborted) setCargando(false);
      }
    };

    cargar();

    return () => controller.abort();
  }, [idComp, intento]);

  const competencia = competencias.find((item) => item.idComp === idComp) ?? null;

  const cambiarCompetencia = (e) => {
    setIdComp(e.target.value);
    setGrupos([]);
    setError('');
    setCargando(false);
  };

  const sinCompetencias = !cargandoCompetencias && !errorCompetencias
    && competencias.length === 0;
  const sinDatos = !idComp
    || cargando
    || Boolean(error)
    || sinCompetencias
    || grupos.length === 0;

  return (
    <div>
      <div className="reportes-toolbar">
        <div className="reportes-filtro">
          <label htmlFor="podio-competencia">{t('Competencia')}</label>
          <select
            id="podio-competencia"
            value={idComp}
            onChange={cambiarCompetencia}
            disabled={cargandoCompetencias || Boolean(errorCompetencias)}
          >
            <option value="">{t('Seleccione una competencia')}</option>
            {competencias.map((item) => (
              <option key={item.idComp} value={item.idComp}>
                {item.nombreComp}
              </option>
            ))}
          </select>
        </div>

        <BotonDescargaPdf
          deshabilitado={sinDatos}
          alGenerar={() => generarPdfPodio({ grupos, competencia })}
        />
      </div>

      {cargandoCompetencias ? (
        <span className="reportes-estado">
          {t('Cargando competencias...')}
        </span>
      ) : errorCompetencias ? (
        <div className="reportes-error" role="alert">
          <span>{t(errorCompetencias)}</span>
          <button
            type="button"
            className="reportes-reintentar"
            onClick={onReintentarCompetencias}
          >
            {t('Reintentar')}
          </button>
        </div>
      ) : sinCompetencias ? (
        <EstadoVacio icono={Trophy} mensaje={MENSAJE_SIN_COMPETENCIAS} />
      ) : !idComp ? (
        <EstadoVacio icono={Trophy} mensaje={MENSAJE_SIN_SELECCION} />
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
      ) : grupos.length === 0 ? (
        <EstadoVacio icono={Trophy} mensaje={MENSAJE_VACIO} />
      ) : (
        <div className="reportes-grupos">
          {grupos.map((grupo) => (
            <section
              key={grupo.idTipoPrueba}
              className="reportes-grupo"
              aria-label={grupo.nombrePrueba}
            >
              <h2 className="reportes-grupo-titulo">{grupo.nombrePrueba}</h2>
              <div className="reportes-tabla-wrapper">
                <table className="reportes-tabla">
                  <thead>
                    <tr>
                      <th>{t('Puesto')}</th>
                      <th>{t('Atleta')}</th>
                      <th>{t('País')}</th>
                      <th>{t('Marca')}</th>
                      <th>{t('Unidad')}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {grupo.marcas.map((marca) => (
                      <tr key={marca.idMarca}>
                        <td>{formatearPuesto(marca.puesto)}</td>
                        <td>{nombreAtleta(marca)}</td>
                        <td>{marca.nombrePais || VALOR_AUSENTE}</td>
                        <td>{formatearValor(marca.valorMarca)}</td>
                        <td>{marca.unidadMedida || VALOR_AUSENTE}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
