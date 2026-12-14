import { useEffect, useRef, useState } from 'react';
import { Search, Plus, Pencil, Trash2 } from 'lucide-react';
import Swal from 'sweetalert2';
import {
  eliminarEntrenador,
  obtenerEntrenador,
  obtenerEntrenadores,
} from '../api/entrenadorApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import ModalEntrenador from '../components/ModalEntrenador';
import Paginacion from '../components/Paginacion';

const TAMANO_PAGINA = 10;
const MENSAJE_GENERICO =
  'No se pudo completar la operación. Intente nuevamente.';

const textoInscripciones = (cantidad) =>
  cantidad === 1
    ? '1 inscripción quedará sin entrenador'
    : `${cantidad} inscripciones quedarán sin entrenador`;

export default function ListadoEntrenadores() {
  const { puedeGestionar } = useAuth();
  const [entrenadores, setEntrenadores] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced, setBusquedaDebounced] = useState('');
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [entrenadorEditar, setEntrenadorEditar] = useState(null);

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

    const cargarEntrenadores = async () => {
      setCargando(true);
      setError('');
      const esMutacion = recargaMutacionRef.current;

      try {
        const data = await obtenerEntrenadores({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        const contenido = data.content ?? [];
        const total = data.totalElements ?? 0;
        setEntrenadores(contenido);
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
        setEntrenadores([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          'No se pudieron cargar los entrenadores. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarEntrenadores();

    return () => controller.abort();
  }, [page, busquedaDebounced, refresh]);

  const solicitarRecarga = () => {
    recargaMutacionRef.current = true;
    setRefresh((prev) => prev + 1);
  };

  const cambiarPagina = (nuevaPagina) => {
    recargaMutacionRef.current = false;
    setPage(nuevaPagina);
  };

  const handleNuevo = () => {
    setEntrenadorEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (entrenador) => {
    setEntrenadorEditar(entrenador);
    setIsModalOpen(true);
  };

  const handleEliminar = async (entrenador) => {
    let detalle;
    try {
      detalle = await obtenerEntrenador(entrenador.ci);
    } catch (err) {
      const mensaje = err?.message || '';
      if (/No existe un entrenador con el CI/i.test(mensaje)) {
        Swal.fire('Atención', mensaje, 'error');
        solicitarRecarga();
        return;
      }
      Swal.fire('Error', MENSAJE_GENERICO, 'error');
      return;
    }

    const datos = detalle || entrenador;
    const inscripciones = datos.inscripcionesAsociadas ?? 0;

    const result = await Swal.fire({
      title: '¿Estás seguro?',
      text: `Eliminarás al entrenador ${datos.nombre} ${datos.apellidos} (CI ${datos.ci}). ${textoInscripciones(inscripciones)}. Esta acción no se puede deshacer.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonColor: '#ea580c',
      cancelButtonColor: '#64748b',
      confirmButtonText: 'Sí, eliminar',
      cancelButtonText: 'Cancelar',
    });

    if (!result.isConfirmed) return;

    try {
      await eliminarEntrenador(entrenador.ci);
      Swal.fire('¡Eliminado!', 'El entrenador ha sido borrado.', 'success');
      solicitarRecarga();
    } catch (err) {
      const mensaje = err?.message || '';
      if (/No existe un entrenador con el CI/i.test(mensaje)) {
        Swal.fire('Atención', mensaje, 'error');
        solicitarRecarga();
        return;
      }
      Swal.fire('Error', MENSAJE_GENERICO, 'error');
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Entrenadores</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> Nuevo Entrenador
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por CI, nombre o apellidos..."
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>
        </div>

        <table className="tabla-datos">
          <thead>
            <tr>
              <th>CI</th>
              <th>Nombre</th>
              <th>Apellidos</th>
              <th>Dirección</th>
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="5" className="text-center" style={{ padding: '2rem' }}>
                  Cargando entrenadores...
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="5"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {error}
                </td>
              </tr>
            ) : entrenadores.length === 0 ? (
              <tr>
                <td colSpan="5" className="text-center" style={{ padding: '2rem' }}>
                  {totalElements === 0
                    ? 'No se encontraron entrenadores'
                    : 'No hay entrenadores en esta página.'}
                </td>
              </tr>
            ) : (
              entrenadores.map((entrenador) => (
                <tr key={entrenador.ci}>
                  <td className="font-bold">{entrenador.ci}</td>
                  <td>{entrenador.nombre}</td>
                  <td>{entrenador.apellidos}</td>
                  <td>{entrenador.direccion || '---'}</td>
                  {puedeGestionar && (
                    <td>
                      <div className="acciones">
                        <button
                          className="btn-accion btn-editar"
                          title="Editar"
                          onClick={() => handleEditar(entrenador)}
                        >
                          <Pencil size={18} />
                        </button>
                        <button
                          className="btn-accion btn-eliminar"
                          title="Eliminar"
                          onClick={() => handleEliminar(entrenador)}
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

        <Paginacion
          page={page}
          size={TAMANO_PAGINA}
          totalElements={totalElements}
          totalPages={totalPages}
          onPageChange={cambiarPagina}
          disabled={cargando}
        />
      </div>

      <ModalEntrenador
        key={entrenadorEditar ? entrenadorEditar.ci : 'nuevo'}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        entrenadorEditar={entrenadorEditar}
        onGuardado={solicitarRecarga}
      />
    </div>
  );
}
