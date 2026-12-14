import { useEffect, useState } from 'react';
import { obtenerCompetenciasElegibles } from '../api/reporteApi';
import MedalleroReporte from '../components/MedalleroReporte';
import PodioReporte from '../components/PodioReporte';
import ProgresionReporte from '../components/ProgresionReporte';
import { useI18n } from '../i18n/useI18n.js';
import './Reportes.css';

export const MENSAJE_ERROR_COMPETENCIAS =
  'No se pudieron cargar las competencias.';

const PESTANAS = [
  { id: 'medallero', etiqueta: 'Medallero' },
  { id: 'podio', etiqueta: 'Podio' },
  { id: 'progresion', etiqueta: 'Progresión' },
];

export default function Reportes() {
  const { t } = useI18n();
  const [pestana, setPestana] = useState('medallero');
  const [competencias, setCompetencias] = useState([]);
  const [cargandoCompetencias, setCargandoCompetencias] = useState(true);
  const [errorCompetencias, setErrorCompetencias] = useState('');
  const [intentoCompetencias, setIntentoCompetencias] = useState(0);

  useEffect(() => {
    let activo = true;
    const controller = new AbortController();

    const cargarCompetencias = async () => {
      setCargandoCompetencias(true);
      setErrorCompetencias('');

      try {
        const datos = await obtenerCompetenciasElegibles({
          signal: controller.signal,
        });
        if (!activo) return;
        setCompetencias(Array.isArray(datos) ? datos : []);
      } catch (err) {
        if (!activo || err?.name === 'AbortError') return;
        setCompetencias([]);
        setErrorCompetencias(MENSAJE_ERROR_COMPETENCIAS);
      } finally {
        if (activo) setCargandoCompetencias(false);
      }
    };

    cargarCompetencias();

    return () => {
      activo = false;
      controller.abort();
    };
  }, [intentoCompetencias]);

  const reintentarCompetencias = () =>
    setIntentoCompetencias((prev) => prev + 1);

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">{t('Reportes')}</h1>
      </div>

      <div className="reportes-card">
        <div
          className="reportes-tabs"
          role="tablist"
          aria-label={t('Reportes')}
        >
          {PESTANAS.map((item) => (
            <button
              key={item.id}
              type="button"
              role="tab"
              id={`tab-${item.id}`}
              aria-selected={pestana === item.id}
              aria-controls={`panel-${item.id}`}
              className={`reportes-tab ${
                pestana === item.id ? 'reportes-tab--activa' : ''
              }`}
              onClick={() => setPestana(item.id)}
            >
              {t(item.etiqueta)}
            </button>
          ))}
        </div>

        <div
          role="tabpanel"
          id="panel-medallero"
          aria-labelledby="tab-medallero"
          hidden={pestana !== 'medallero'}
          className="reportes-panel"
        >
          <MedalleroReporte
            competencias={competencias}
            cargandoCompetencias={cargandoCompetencias}
            errorCompetencias={errorCompetencias}
            onReintentarCompetencias={reintentarCompetencias}
          />
        </div>

        <div
          role="tabpanel"
          id="panel-podio"
          aria-labelledby="tab-podio"
          hidden={pestana !== 'podio'}
          className="reportes-panel"
        >
          <PodioReporte
            competencias={competencias}
            cargandoCompetencias={cargandoCompetencias}
            errorCompetencias={errorCompetencias}
            onReintentarCompetencias={reintentarCompetencias}
          />
        </div>

        <div
          role="tabpanel"
          id="panel-progresion"
          aria-labelledby="tab-progresion"
          hidden={pestana !== 'progresion'}
          className="reportes-panel"
        >
          <ProgresionReporte />
        </div>
      </div>
    </div>
  );
}
