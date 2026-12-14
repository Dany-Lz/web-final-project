import { useEffect, useRef, useState } from 'react';
import { Search, Plus, Pencil, Trash2 } from 'lucide-react';
import Swal from 'sweetalert2';
import { eliminarSede, obtenerSedes } from '../api/sedeApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import ModalSede from '../components/ModalSede';
import Paginacion from '../components/Paginacion';

const TAMANO_PAGINA = 10;

export default function ListadoSedes() {
  const { puedeGestionar } = useAuth();
  const [sedes, setSedes] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced, setBusquedaDebounced] = useState('');
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [sedeEditar, setSedeEditar] = useState(null);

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

    const cargarSedes = async () => {
      setCargando(true);
      setError('');
      const esMutacion = recargaMutacionRef.current;

      try {
        const data = await obtenerSedes({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        const contenido = data.content ?? [];
        const total = data.totalElements ?? 0;
        setSedes(contenido);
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
        setSedes([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          'No se pudieron cargar las sedes. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarSedes();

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
    setSedeEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (sede) => {
    setSedeEditar(sede);
    setIsModalOpen(true);
  };

  const handleEliminar = async (sede) => {
    const result = await Swal.fire({
      title: '¿Estás seguro?',
      text: `Eliminarás la sede ${sede.id} - ${sede.nombre}. Esta acción no se puede deshacer.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonColor: '#ea580c',
      cancelButtonColor: '#64748b',
      confirmButtonText: 'Sí, eliminar',
      cancelButtonText: 'Cancelar',
    });

    if (!result.isConfirmed) return;

    try {
      await eliminarSede(sede.id);
      Swal.fire('¡Eliminado!', 'La sede ha sido borrada.', 'success');
      solicitarRecarga();
    } catch (err) {
      const mensaje = err?.message || '';
      if (/competencias asociadas/i.test(mensaje)) {
        Swal.fire('Atención', mensaje, 'error');
        return;
      }
      if (/No existe una sede con el ID/i.test(mensaje)) {
        Swal.fire('Atención', mensaje, 'error');
        solicitarRecarga();
        return;
      }
      Swal.fire(
        'Error',
        'No se pudo eliminar la sede. Intente nuevamente.',
        'error',
      );
    }
  };

  const handleGuardado = () => {
    solicitarRecarga();
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Sedes</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> Nueva Sede
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por ID, nombre, ciudad o país..."
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>
        </div>

        <table className="tabla-datos">
          <thead>
            <tr>
              <th>ID</th>
              <th>Nombre</th>
              <th>Ciudad</th>
              <th>País</th>
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="5" className="text-center" style={{ padding: '2rem' }}>
                  Cargando sedes...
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
            ) : sedes.length === 0 ? (
              <tr>
                <td colSpan="5" className="text-center" style={{ padding: '2rem' }}>
                  {totalElements === 0
                    ? 'No se encontraron sedes'
                    : 'No hay sedes en esta página.'}
                </td>
              </tr>
            ) : (
              sedes.map((sede) => (
                <tr key={sede.id}>
                  <td className="font-bold">{sede.id}</td>
                  <td>{sede.nombre}</td>
                  <td>{sede.nombreCiudad}</td>
                  <td>{sede.nombrePais}</td>
                  {puedeGestionar && (
                    <td>
                      <div className="acciones">
                        <button
                          className="btn-accion btn-editar"
                          title="Editar"
                          onClick={() => handleEditar(sede)}
                        >
                          <Pencil size={18} />
                        </button>
                        <button
                          className="btn-accion btn-eliminar"
                          title="Eliminar"
                          onClick={() => handleEliminar(sede)}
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

      <ModalSede
        key={sedeEditar ? sedeEditar.id : 'nueva'}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        sedeEditar={sedeEditar}
        onGuardado={handleGuardado}
      />
    </div>
  );
}
