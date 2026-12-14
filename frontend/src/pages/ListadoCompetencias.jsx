import { useEffect, useRef, useState } from 'react';
import { Search, Plus, Pencil, Play, Flag, Trash2, Trophy } from 'lucide-react';
import Swal from 'sweetalert2';
import { COLOR_CANCELAR, COLOR_PRIMARIO } from '../utils/tema';
import EstadoVacio from '../components/EstadoVacio';
import {
  cambiarEstadoCompetencia,
  eliminarCompetencia,
  obtenerCompetencia,
  obtenerCompetencias,
} from '../api/competenciaApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import './ListadoCompetencias.css';
import ModalCompetencia from '../components/ModalCompetencia';
import Paginacion from '../components/Paginacion';
import { useI18n } from '../i18n/useI18n.js';

const TAMANO_PAGINA = 10;

const formatFecha = (fecha) => {
  if (!fecha) return '—';
  const [anio, mes, dia] = fecha.split('-');
  return `${dia}/${mes}/${anio}`;
};

const claseEstado = (estado) => {
  if (estado === 'Programada') return ' badge--programada';
  if (estado === 'En curso') return ' badge--en-curso';
  if (estado === 'Finalizada') return ' badge--finalizada';
  return '';
};

export default function ListadoCompetencias() {
  const { t } = useI18n();
  const { puedeGestionar } = useAuth();
  const [competencias, setCompetencias] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced, setBusquedaDebounced] = useState('');
  const [estado, setEstado] = useState('');
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [competenciaEditar, setCompetenciaEditar] = useState(null);

  const recargaMutacionRef = useRef(false);

  useEffect(() => {
    if (busqueda === busquedaDebounced) return undefined;

    const timer = setTimeout(() => {
      recargaMutacionRef.current = false;
      setBusquedaDebounced(busqueda);
      setPage(0);
    }, 500);

    return () => clearTimeout(timer);
  }, [busqueda, busquedaDebounced]);

  useEffect(() => {
    const controller = new AbortController();

    const cargarCompetencias = async () => {
      setCargando(true);
      setError('');
      const esMutacion = recargaMutacionRef.current;

      try {
        const data = await obtenerCompetencias({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          estado,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        const contenido = data.content ?? [];
        const total = data.totalElements ?? 0;
        setCompetencias(contenido);
        setTotalElements(total);
        setTotalPages(paginas);

        if (contenido.length === 0) {
          if (esMutacion) {
            if (page > 0) {
              setPage(page - 1);
              return;
            }
            recargaMutacionRef.current = false;
          } else if (total > 0) {
            const ultimaPagina = Math.max(paginas - 1, 0);
            if (page < ultimaPagina) {
              setPage(ultimaPagina);
              return;
            }
          }
        }

        if (esMutacion) {
          recargaMutacionRef.current = false;
        }
      } catch (err) {
        if (err.name === 'AbortError' || controller.signal.aborted) return;
        recargaMutacionRef.current = false;
        setCompetencias([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          'No se pudieron cargar las competencias. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarCompetencias();

    return () => controller.abort();
  }, [page, busquedaDebounced, estado, refresh]);

  const solicitarRecarga = () => {
    recargaMutacionRef.current = true;
    setRefresh((prev) => prev + 1);
  };

  const cambiarPagina = (nuevaPagina) => {
    recargaMutacionRef.current = false;
    setPage(nuevaPagina);
  };

  const cambiarEstadoFiltro = (e) => {
    recargaMutacionRef.current = false;
    setEstado(e.target.value);
    setPage(0);
  };

  const handleNuevo = () => {
    setCompetenciaEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (competencia) => {
    setCompetenciaEditar(competencia);
    setIsModalOpen(true);
  };

  const cambiarEstado = async (competencia, textoAccion, nuevoEstado) => {
    const esInicio = textoAccion === 'Iniciar';
    const resultado = await Swal.fire({
      title: t(esInicio ? '¿Iniciar competencia?' : '¿Finalizar competencia?'),
      text: t(
        esInicio
          ? 'Iniciarás la competencia {id} - {nombre}.'
          : 'Finalizarás la competencia {id} - {nombre}.',
        { id: competencia.id, nombre: competencia.nombre },
      ),
      icon: 'warning',
      showCancelButton: true,
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
      confirmButtonText: t(esInicio ? 'Sí, iniciar' : 'Sí, finalizar'),
      cancelButtonText: t('Cancelar'),
    });

    if (!resultado.isConfirmed) return;

    try {
      await cambiarEstadoCompetencia(competencia.id, nuevoEstado);
      await Swal.fire(
        t('¡Actualizado!'),
        t('La competencia pasó a "{estado}".', { estado: t(nuevoEstado) }),
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      await Swal.fire(
        t('Error'),
        t(err.message || 'No se pudo cambiar el estado de la competencia.'),
        'error',
      );
    }
  };

  const eliminar = async (competencia) => {
    let detalle;
    try {
      detalle = await obtenerCompetencia(competencia.id);
    } catch (err) {
      await Swal.fire(
        t('Error'),
        t(err.message || 'No se pudo cargar el detalle de la competencia.'),
        'error',
      );
      return;
    }

    const inscripciones = detalle.inscripcionesAsociadas ?? 0;
    const detalleTexto = [
      t('Código: {id}', { id: detalle.id }),
      t('Nombre: {nombre}', { nombre: detalle.nombre }),
      t('Sede: {sede}', { sede: detalle.nombreSede }),
      t('Ciudad: {ciudad}', { ciudad: detalle.nombreCiudad }),
      t('Inscripciones asociadas: {cantidad}', { cantidad: inscripciones }),
    ].join('\n');

    if (inscripciones > 0) {
      await Swal.fire(
        t('No se puede eliminar'),
        `${detalleTexto}\n\n${t('La competencia tiene inscripciones asociadas.')}`,
        'warning',
      );
      return;
    }

    const resultado = await Swal.fire({
      title: t('¿Eliminar competencia?'),
      text: `${detalleTexto}\n\n${t('Esta acción no se puede deshacer.')}`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: t('Sí, eliminar'),
      cancelButtonText: t('Cancelar'),
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
    });

    if (!resultado.isConfirmed) return;

    try {
      await eliminarCompetencia(competencia.id);
      await Swal.fire(
        t('¡Eliminada!'),
        t('La competencia fue eliminada correctamente.'),
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      if (err.status === 404) {
        await Swal.fire(
          t('Error'),
          t(err.message || 'La competencia ya no existe.'),
          'error',
        );
        solicitarRecarga();
      } else {
        await Swal.fire(
          t('Error'),
          t(err.message || 'No se pudo eliminar la competencia.'),
          'error',
        );
      }
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">{t('Gestión de Competencias')}</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> {t('Nueva Competencia')}
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar tabla-toolbar--competencias">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder={t('Buscar por nombre, sede o ciudad...')}
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>

          <select
            className="filtro-estado"
            aria-label={t('Filtrar por estado')}
            value={estado}
            onChange={cambiarEstadoFiltro}
          >
            <option value="">{t('Todas')}</option>
            <option value="Programada">{t('Programada')}</option>
            <option value="En curso">{t('En curso')}</option>
            <option value="Finalizada">{t('Finalizada')}</option>
          </select>
        </div>

        <div className="tabla-scroll">
          <table className="tabla-datos">
            <thead>
            <tr>
              <th>{t('Código')}</th>
              <th>{t('Nombre')}</th>
              <th>{t('Estado')}</th>
              <th>{t('Inicio')}</th>
              <th>{t('Fin previsto')}</th>
              <th>{t('Sede')}</th>
              <th>{t('Ciudad')}</th>
              {puedeGestionar && (
                <th className="text-center">{t('Acciones')}</th>
              )}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="8" className="text-center" style={{ padding: '2rem' }}>
                  {t('Cargando competencias...')}
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="8"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {t(error)}
                </td>
              </tr>
            ) : competencias.length === 0 ? (
              <EstadoVacio
                colSpan={8}
                icono={Trophy}
                mensaje={
                  totalElements === 0
                    ? 'No se encontraron competencias'
                    : 'No hay competencias en esta página.'
                }
              />
            ) : (
              competencias.map((competencia) => (
                <tr key={competencia.id}>
                  <td className="font-bold">{competencia.id}</td>
                  <td>{competencia.nombre}</td>
                  <td>
                    <span className={`badge${claseEstado(competencia.estado)}`}>
                      {t(competencia.estado)}
                    </span>
                  </td>
                  <td>{formatFecha(competencia.fechaInicio)}</td>
                  <td>{formatFecha(competencia.fechaFin)}</td>
                  <td>{competencia.nombreSede}</td>
                  <td>{competencia.nombreCiudad}</td>
                  {puedeGestionar && (
                  <td>
                    <div className="acciones">
                      {competencia.estado === 'Programada' && (
                        <button
                          className="btn-accion btn-iniciar"
                          onClick={() =>
                            cambiarEstado(competencia, 'Iniciar', 'En curso')
                          }
                        >
                          <Play size={16} />
                          <span>{t('Iniciar')}</span>
                        </button>
                      )}
                      {competencia.estado === 'En curso' && (
                        <button
                          className="btn-accion btn-finalizar"
                          onClick={() =>
                            cambiarEstado(competencia, 'Finalizar', 'Finalizada')
                          }
                        >
                          <Flag size={16} />
                          <span>{t('Finalizar')}</span>
                        </button>
                      )}
                      <button
                        className="btn-accion btn-eliminar"
                        title={t('Eliminar')}
                        onClick={() => eliminar(competencia)}
                      >
                        <Trash2 size={18} />
                      </button>
                      <button
                        className="btn-accion btn-editar"
                        title={t('Editar')}
                        onClick={() => handleEditar(competencia)}
                      >
                        <Pencil size={18} />
                      </button>
                    </div>
                  </td>
                  )}
                </tr>
              ))
            )}
          </tbody>
          </table>
        </div>

        <Paginacion
          page={page}
          size={TAMANO_PAGINA}
          totalElements={totalElements}
          totalPages={totalPages}
          onPageChange={cambiarPagina}
          disabled={cargando}
        />
      </div>

      <ModalCompetencia
        key={competenciaEditar ? competenciaEditar.id : 'nueva'}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        competenciaEditar={competenciaEditar}
        onGuardado={solicitarRecarga}
      />
    </div>
  );
}
