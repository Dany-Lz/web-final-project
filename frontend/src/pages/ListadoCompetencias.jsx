import { useEffect, useRef, useState } from 'react';
import { Search, Plus, Pencil, Play, Flag, Trash2 } from 'lucide-react';
import Swal from 'sweetalert2';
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
    const resultado = await Swal.fire({
      title: `¿${textoAccion} competencia?`,
      text: `${textoAccion === 'Iniciar' ? 'Iniciarás' : 'Finalizarás'} la competencia ${competencia.id} - ${competencia.nombre}.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonColor: '#2563eb',
      cancelButtonColor: '#64748b',
      confirmButtonText: `Sí, ${textoAccion.toLowerCase()}`,
      cancelButtonText: 'Cancelar',
    });

    if (!resultado.isConfirmed) return;

    try {
      await cambiarEstadoCompetencia(competencia.id, nuevoEstado);
      await Swal.fire(
        '¡Actualizado!',
        `La competencia pasó a "${nuevoEstado}".`,
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      await Swal.fire(
        'Error',
        err.message || 'No se pudo cambiar el estado de la competencia.',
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
        'Error',
        err.message || 'No se pudo cargar el detalle de la competencia.',
        'error',
      );
      return;
    }

    const inscripciones = detalle.inscripcionesAsociadas ?? 0;
    const detalleTexto = [
      `Código: ${detalle.id}`,
      `Nombre: ${detalle.nombre}`,
      `Sede: ${detalle.nombreSede}`,
      `Ciudad: ${detalle.nombreCiudad}`,
      `Inscripciones asociadas: ${inscripciones}`,
    ].join('\n');

    if (inscripciones > 0) {
      await Swal.fire(
        'No se puede eliminar',
        `${detalleTexto}\n\nLa competencia tiene inscripciones asociadas.`,
        'warning',
      );
      return;
    }

    const resultado = await Swal.fire({
      title: '¿Eliminar competencia?',
      text: `${detalleTexto}\n\nEsta acción no se puede deshacer.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: 'Sí, eliminar',
      cancelButtonText: 'Cancelar',
      confirmButtonColor: '#dc2626',
      cancelButtonColor: '#64748b',
    });

    if (!resultado.isConfirmed) return;

    try {
      await eliminarCompetencia(competencia.id);
      await Swal.fire(
        '¡Eliminada!',
        'La competencia fue eliminada correctamente.',
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      if (err.status === 404) {
        await Swal.fire(
          'Error',
          err.message || 'La competencia ya no existe.',
          'error',
        );
        solicitarRecarga();
      } else {
        await Swal.fire(
          'Error',
          err.message || 'No se pudo eliminar la competencia.',
          'error',
        );
      }
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Competencias</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> Nueva Competencia
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar tabla-toolbar--competencias">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por nombre, sede o ciudad..."
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>

          <select
            className="filtro-estado"
            aria-label="Filtrar por estado"
            value={estado}
            onChange={cambiarEstadoFiltro}
          >
            <option value="">Todas</option>
            <option value="Programada">Programada</option>
            <option value="En curso">En curso</option>
            <option value="Finalizada">Finalizada</option>
          </select>
        </div>

        <table className="tabla-datos">
          <thead>
            <tr>
              <th>Código</th>
              <th>Nombre</th>
              <th>Estado</th>
              <th>Inicio</th>
              <th>Fin previsto</th>
              <th>Sede</th>
              <th>Ciudad</th>
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="8" className="text-center" style={{ padding: '2rem' }}>
                  Cargando competencias...
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="8"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {error}
                </td>
              </tr>
            ) : competencias.length === 0 ? (
              <tr>
                <td colSpan="8" className="text-center" style={{ padding: '2rem' }}>
                  {totalElements === 0
                    ? 'No se encontraron competencias'
                    : 'No hay competencias en esta página.'}
                </td>
              </tr>
            ) : (
              competencias.map((competencia) => (
                <tr key={competencia.id}>
                  <td className="font-bold">{competencia.id}</td>
                  <td>{competencia.nombre}</td>
                  <td>
                    <span className={`badge${claseEstado(competencia.estado)}`}>
                      {competencia.estado}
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
                          <span>Iniciar</span>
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
                          <span>Finalizar</span>
                        </button>
                      )}
                      <button
                        className="btn-accion btn-eliminar"
                        title="Eliminar"
                        onClick={() => eliminar(competencia)}
                      >
                        <Trash2 size={18} />
                      </button>
                      <button
                        className="btn-accion btn-editar"
                        title="Editar"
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
