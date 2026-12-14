import { useEffect, useState } from 'react';
import { obtenerMedallero } from '../api/reporteApi';
import { formatearMedallas } from '../utils/formatoReportes';
import { generarPdfMedallero } from '../utils/pdfReportes';
import BotonDescargaPdf from './BotonDescargaPdf';

const MENSAJE_ERROR =
  'No se pudo cargar el medallero. Verifique que el servidor esté encendido.';
const MENSAJE_VACIO = 'No hay países registrados para mostrar en el medallero.';

export default function MedalleroReporte({
  competencias = [],
  cargandoCompetencias = false,
  errorCompetencias = '',
  onReintentarCompetencias,
}) {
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
          <label htmlFor="medallero-competencia">Competencia</label>
          <select
            id="medallero-competencia"
            value={idComp}
            onChange={(e) => setIdComp(e.target.value)}
          >
            <option value="">Todas</option>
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
        <span className="reportes-estado">Cargando competencias...</span>
      )}

      {!cargandoCompetencias && errorCompetencias && (
        <div className="reportes-error" role="alert">
          <span>{errorCompetencias}</span>
          <button
            type="button"
            className="reportes-reintentar"
            onClick={onReintentarCompetencias}
          >
            Reintentar
          </button>
        </div>
      )}

      {cargando ? (
        <span className="reportes-estado">Cargando reporte...</span>
      ) : error ? (
        <div className="reportes-error" role="alert">
          <span>{error}</span>
          <button
            type="button"
            className="reportes-reintentar"
            onClick={() => setIntento((prev) => prev + 1)}
          >
            Reintentar
          </button>
        </div>
      ) : medallero.length === 0 ? (
        <span className="reportes-estado">{MENSAJE_VACIO}</span>
      ) : (
        <div className="reportes-tabla-wrapper">
          <table className="reportes-tabla">
            <thead>
              <tr>
                <th>País</th>
                <th>Medallas</th>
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
