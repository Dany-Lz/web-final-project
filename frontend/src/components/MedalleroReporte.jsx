import { useEffect, useState } from 'react';
import { Trophy } from 'lucide-react';
import { obtenerMedallero } from '../api/reporteApi';
import { formatearMedallas } from '../utils/formatoReportes';
import { generarPdfMedallero } from '../utils/pdfReportes';
import BotonDescargaPdf from './BotonDescargaPdf';
import EstadoVacio from './EstadoVacio';
import { useI18n } from '../i18n/useI18n.js';

const MENSAJE_ERROR =
  'No se pudo cargar el medallero. Verifique que el servidor esté encendido.';
const MENSAJE_VACIO = 'No hay países registrados para mostrar en el medallero.';

export default function MedalleroReporte({
  competencias = [],
  cargandoCompetencias = false,
  errorCompetencias = '',
  onReintentarCompetencias,
}) {
  const { t } = useI18n();
  const [idComp, setIdComp] = useState('');
  const [medallero, setMedallero] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    const cargar = async () => {
      setCargando(true);
      setError('');

      try {
        const datos = await obtenerMedallero({
          idComp,
          signal: controller.signal,
        });
        if (controller.signal.aborted) return;
        setMedallero(Array.isArray(datos) ? datos : []);
      } catch (err) {
        if (err?.name === 'AbortError' || controller.signal.aborted) return;
        setMedallero([]);
        setError(MENSAJE_ERROR);
      } finally {
        if (!controller.signal.aborted) setCargando(false);
      }
    };

    cargar();

    return () => controller.abort();
  }, [idComp, intento]);

  const competencia = competencias.find((item) => item.idComp === idComp) ?? null;
  const sinDatos = cargando || Boolean(error) || medallero.length === 0;

  return (
    <div>
      <div className="reportes-toolbar">
        <div className="reportes-filtro">
          <label htmlFor="medallero-competencia">{t('Competencia')}</label>
          <select
            id="medallero-competencia"
            value={idComp}
            onChange={(e) => setIdComp(e.target.value)}
          >
            <option value="">{t('Todas')}</option>
            {competencias.map((item) => (
              <option key={item.idComp} value={item.idComp}>
                {item.nombreComp}
              </option>
            ))}
          </select>
        </div>

        <BotonDescargaPdf
          deshabilitado={sinDatos}
          alGenerar={() => generarPdfMedallero({ medallero, competencia })}
        />
      </div>

      {cargandoCompetencias && (
        <span className="reportes-estado">
          {t('Cargando competencias...')}
        </span>
      )}

      {!cargandoCompetencias && errorCompetencias && (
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
      )}

      {cargando ? (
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
      ) : medallero.length === 0 ? (
        <EstadoVacio icono={Trophy} mensaje={MENSAJE_VACIO} />
      ) : (
        <div className="reportes-tabla-wrapper">
          <table className="reportes-tabla">
            <thead>
              <tr>
                <th>{t('País')}</th>
                <th>{t('Medallas')}</th>
              </tr>
            </thead>
            <tbody>
              {medallero.map((fila) => (
                <tr key={fila.idPais}>
                  <td>{fila.nombrePais}</td>
                  <td>{formatearMedallas(fila.totalMedallas)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
