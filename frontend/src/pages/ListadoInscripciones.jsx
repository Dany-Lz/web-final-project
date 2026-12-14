import { useEffect, useRef, useState } from 'react';
import { Search, Plus, Pencil, Trash2, Activity, ClipboardList } from 'lucide-react';
import Swal from 'sweetalert2';
import { COLOR_CANCELAR, COLOR_PRIMARIO } from '../utils/tema';
import EstadoVacio from '../components/EstadoVacio';
import {
  eliminarInscripcion,
  obtenerInscripcion,
  obtenerInscripciones,
} from '../api/inscripcionApi';
import { obtenerTodasLasCompetencias } from '../api/competenciaApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import './ListadoInscripciones.css';
import ModalInscripcion from '../components/ModalInscripcion';
import ModalMarca from '../components/ModalMarca';
import Paginacion from '../components/Paginacion';
import { useI18n } from '../i18n/useI18n.js';

const TAMANO_PAGINA = 10;
const MENSAJE_GENERICO = 'No se pudo completar la operación. Intente nuevamente.';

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

export default function ListadoInscripciones() {
  const { t } = useI18n();
  const { puedeGestionar } = useAuth();
  const [inscripciones, setInscripciones] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced, setBusquedaDebounced] = useState('');
  const [idComp, setIdComp] = useState('');
  const [estadoComp, setEstadoComp] = useState('');
  const [completada, setCompletada] = useState('');
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const [competenciasFiltro, setCompetenciasFiltro] = useState([]);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [inscripcionEditar, setInscripcionEditar] = useState(null);

  const [isModalMarcaOpen, setIsModalMarcaOpen] = useState(false);
  const [inscripcionMarca, setInscripcionMarca] = useState(null);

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
    let activo = true;

    const cargarCompetencias = async () => {
      try {
        const datos = await obtenerTodasLasCompetencias();
        if (activo) {
          setCompetenciasFiltro(Array.isArray(datos) ? datos : []);
        }
      } catch {
        if (activo) setCompetenciasFiltro([]);
      }
    };

    cargarCompetencias();

    return () => {
      activo = false;
    };
  }, []);

  useEffect(() => {
    const controller = new AbortController();

    const cargarInscripciones = async () => {
      setCargando(true);
      setError('');
      const esMutacion = recargaMutacionRef.current;

      try {
        const data = await obtenerInscripciones({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          idComp,
          estadoComp,
          completada,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        const contenido = data.content ?? [];
        const total = data.totalElements ?? 0;
        setInscripciones(contenido);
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
        setInscripciones([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          'No se pudieron cargar las inscripciones. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarInscripciones();

    return () => controller.abort();
  }, [page, busquedaDebounced, idComp, estadoComp, completada, refresh]);

  const solicitarRecarga = () => {
    recargaMutacionRef.current = true;
    setRefresh((prev) => prev + 1);
  };

  const cambiarPagina = (nuevaPagina) => {
    recargaMutacionRef.current = false;
    setPage(nuevaPagina);
  };

  const cambiarFiltro = (setter) => (e) => {
    recargaMutacionRef.current = false;
    setter(e.target.value);
    setPage(0);
  };

  const handleNuevo = () => {
    setInscripcionEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (inscripcion) => {
    setInscripcionEditar(inscripcion);
    setIsModalOpen(true);
  };

  const handleAnadirMarca = (inscripcion) => {
    if (inscripcion.estadoComp === 'Programada') return;
    setInscripcionMarca(inscripcion);
    setIsModalMarcaOpen(true);
  };

  const eliminar = async (inscripcion) => {
    let detalle;
    try {
      detalle = await obtenerInscripcion(
        inscripcion.idAtleta,
        inscripcion.idComp,
      );
    } catch (err) {
      if (err.status === 404) {
        await Swal.fire(
          t('Información'),
          t(err.message || 'La inscripción ya no existe.'),
          'info',
        );
        solicitarRecarga();
      } else {
        await Swal.fire(
          t('Error'),
          t(err.message || 'No se pudo cargar el detalle de la inscripción.'),
          'error',
        );
      }
      return;
    }

    const marcas = detalle.marcasAsociadas ?? 0;
    const detalleTexto = [
      t('Atleta: {nombre}', {
        nombre: detalle.nombreAtleta ?? inscripcion.nombreAtleta,
      }),
      t('CI: {ci}', { ci: detalle.idAtleta ?? inscripcion.idAtleta }),
      t('Competencia: {competencia}', {
        competencia: detalle.nombreComp ?? inscripcion.nombreComp,
      }),
      t('Marcas asociadas: {cantidad}', { cantidad: marcas }),
    ].join('\n');

    const advertenciaCascada =
      marcas > 0
        ? `\n\n${t('Las {cantidad} marcas asociadas se eliminarán en cascada.', {
            cantidad: marcas,
          })}`
        : '';

    const confirmacion = await Swal.fire({
      title: t('¿Eliminar inscripción?'),
      text: `${detalleTexto}${advertenciaCascada}\n\n${t('Esta acción no se puede deshacer.')}`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: t('Sí, eliminar'),
      cancelButtonText: t('Cancelar'),
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
    });

    if (!confirmacion.isConfirmed) return;

    try {
      await eliminarInscripcion(inscripcion.idAtleta, inscripcion.idComp);
      await Swal.fire(
        t('¡Eliminada!'),
        t('La inscripción fue eliminada correctamente.'),
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      if (err.status === 404) {
        await Swal.fire(
          t('Información'),
          t(err.message || 'La inscripción ya no existe.'),
          'info',
        );
        solicitarRecarga();
      } else if (!err.status || err.status >= 500) {
        await Swal.fire(t('Error'), t(MENSAJE_GENERICO), 'error');
      } else {
        await Swal.fire(
          t('Error'),
          t(err.message || 'No se pudo eliminar la inscripción.'),
          'error',
        );
      }
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">{t('Gestión de Inscripciones')}</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> {t('Nueva Inscripción')}
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar tabla-toolbar--inscripciones">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder={t('Buscar por atleta o CI...')}
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>

          <div className="filtros-inscripciones">
            <select
              className="filtro-inscripcion"
              aria-label={t('Filtrar por competencia')}
              value={idComp}
              onChange={cambiarFiltro(setIdComp)}
            >
              <option value="">{t('Todas las competencias')}</option>
              {competenciasFiltro.map((competencia) => (
                <option key={competencia.id} value={competencia.id}>
                  {competencia.nombre}
                </option>
              ))}
            </select>

            <select
              className="filtro-inscripcion"
              aria-label={t('Filtrar por estado de competencia')}
              value={estadoComp}
              onChange={cambiarFiltro(setEstadoComp)}
            >
              <option value="">{t('Todos los estados')}</option>
              <option value="Programada">{t('Programada')}</option>
              <option value="En curso">{t('En curso')}</option>
              <option value="Finalizada">{t('Finalizada')}</option>
            </select>

            <select
              className="filtro-inscripcion"
              aria-label={t('Filtrar por finalización')}
              value={completada}
              onChange={cambiarFiltro(setCompletada)}
            >
              <option value="">{t('Todas las inscripciones')}</option>
              <option value="true">{t('Completadas')}</option>
              <option value="false">{t('Pendientes')}</option>
            </select>
          </div>
        </div>

        <div className="tabla-scroll">
          <table className="tabla-datos">
            <thead>
            <tr>
              <th>{t('Atleta')}</th>
              <th>{t('Competencia')}</th>
              <th>{t('Fecha de inicio')}</th>
              <th>{t('Fecha de fin real')}</th>
              <th>{t('Resultado')}</th>
              <th>{t('Medallas')}</th>
              <th>{t('Completada')}</th>
              <th>{t('Entrenador')}</th>
              {puedeGestionar && (
                <th className="text-center">{t('Acciones')}</th>
              )}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="9" className="text-center" style={{ padding: '2rem' }}>
                  {t('Cargando inscripciones...')}
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="9"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {t(error)}
                </td>
              </tr>
            ) : inscripciones.length === 0 ? (
              <EstadoVacio
                colSpan={9}
                icono={ClipboardList}
                mensaje={
                  totalElements === 0
                    ? 'No se encontraron inscripciones'
                    : 'No hay inscripciones en esta página.'
                }
              />
            ) : (
              inscripciones.map((inscripcion) => (
                <tr
                  key={`${inscripcion.idAtleta}-${inscripcion.idComp}`}
                >
                  <td>
                    <div className="celda-principal">
                      {inscripcion.nombreAtleta}
                    </div>
                    <div className="celda-secundaria">
                      {inscripcion.idAtleta}
                    </div>
                  </td>
                  <td>
                    <div className="celda-principal">
                      {inscripcion.nombreComp}
                    </div>
                    <span
                      className={`badge${claseEstado(inscripcion.estadoComp)}`}
                    >
                      {t(inscripcion.estadoComp)}
                    </span>
                  </td>
                  <td>{formatFecha(inscripcion.fechaInicioInsc)}</td>
                  <td>{formatFecha(inscripcion.fechaFinReal)}</td>
                  <td>{inscripcion.resultado}</td>
                  <td>{inscripcion.cantMedallas ?? 0}</td>
                  <td>
                    <span
                      className={
                        inscripcion.estaCompleta
                          ? 'badge badge--completada'
                          : 'badge badge--pendiente'
                      }
                    >
                      {inscripcion.estaCompleta ? t('Sí') : t('No')}
                    </span>
                  </td>
                  <td>
                    {inscripcion.nombreEntrenador || t('Sin entrenador')}
                  </td>
                  {puedeGestionar && (
                  <td>
                    <div className="acciones">
                      <button
                        className="btn-accion btn-marca"
                        title={t('Añadir marca')}
                        disabled={inscripcion.estadoComp === 'Programada'}
                        onClick={() => handleAnadirMarca(inscripcion)}
                      >
                        <Activity size={18} />
                      </button>
                      <button
                        className="btn-accion btn-editar"
                        title={t('Editar')}
                        onClick={() => handleEditar(inscripcion)}
                      >
                        <Pencil size={18} />
                      </button>
                      <button
                        className="btn-accion btn-eliminar"
                        title={t('Eliminar')}
                        onClick={() => eliminar(inscripcion)}
                      >
                        <Trash2 size={18} />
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

      {isModalOpen && (
        <ModalInscripcion
          key={
            inscripcionEditar
              ? `${inscripcionEditar.idAtleta}-${inscripcionEditar.idComp}`
              : 'nueva'
          }
          isOpen={isModalOpen}
          onClose={() => setIsModalOpen(false)}
          inscripcionEditar={inscripcionEditar}
          onGuardado={solicitarRecarga}
        />
      )}

      {isModalMarcaOpen && (
        <ModalMarca
          key={`${inscripcionMarca?.idAtleta}-${inscripcionMarca?.idComp}`}
          isOpen={isModalMarcaOpen}
          onClose={() => setIsModalMarcaOpen(false)}
          inscripcion={inscripcionMarca}
          marcaEditar={null}
          onGuardado={solicitarRecarga}
        />
      )}
    </div>
  );
}
