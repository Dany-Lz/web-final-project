import { useEffect, useState } from "react";
import { Search, Plus, Pencil, Trash2 } from "lucide-react";
import Swal from "sweetalert2";
import { eliminarCiudad, obtenerCiudades } from "../api/ciudadApi";
import { useAuth } from "../auth/useAuth";
import "./ListadoAtletas.css";
import ModalCiudad from "../components/ModalCiudad";
import Paginacion from "../components/Paginacion";

const TAMANO_PAGINA = 10;

export default function ListadoCiudades() {
  const { puedeGestionar } = useAuth();
  const [ciudades, setCiudades] = useState([]);
  const [busqueda, setBusqueda] = useState("");
  const [busquedaDebounced, setBusquedaDebounced] = useState("");
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [ciudadEditar, setCiudadEditar] = useState(null);

  useEffect(() => {
    if (busqueda === busquedaDebounced) return undefined;

    const timer = setTimeout(() => {
      setBusquedaDebounced(busqueda);
      setPage(0);
    }, 500);

    return () => clearTimeout(timer);
  }, [busqueda, busquedaDebounced]);

  useEffect(() => {
    const controller = new AbortController();

    const cargarCiudades = async () => {
      setCargando(true);
      setError("");

      try {
        const data = await obtenerCiudades({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        setCiudades(data.content ?? []);
        setTotalElements(data.totalElements ?? 0);
        setTotalPages(paginas);

        const ultimaPagina = Math.max(paginas - 1, 0);
        if (page > ultimaPagina) {
          setPage(ultimaPagina);
        }
      } catch (err) {
        if (err.name === "AbortError" || controller.signal.aborted) return;
        setCiudades([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          "No se pudieron cargar las ciudades. Verifique que el servidor esté encendido.",
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarCiudades();

    return () => controller.abort();
  }, [page, busquedaDebounced, refresh]);

  const handleNuevo = () => {
    setCiudadEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (ciudad) => {
    setCiudadEditar(ciudad);
    setIsModalOpen(true);
  };

  const handleEliminar = async (ciudad) => {
    const result = await Swal.fire({
      title: "¿Estás seguro?",
      text: `Eliminarás la ciudad ${ciudad.nombre}. Esta acción no se puede deshacer.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#ea580c",
      cancelButtonColor: "#64748b",
      confirmButtonText: "Sí, eliminar",
      cancelButtonText: "Cancelar",
    });

    if (!result.isConfirmed) return;

    try {
      await eliminarCiudad(ciudad.id);
      Swal.fire("¡Eliminado!", "La ciudad ha sido borrada.", "success");
      setRefresh((prev) => prev + 1);
    } catch (err) {
      Swal.fire("Atención", err.message, "error");
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Ciudades</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> Nueva Ciudad
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por ID, nombre o país..."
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
              <th>País</th>
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="4" className="text-center" style={{ padding: "2rem" }}>
                  Cargando ciudades...
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="4"
                  className="text-center tabla-error"
                  style={{ padding: "2rem" }}
                >
                  {error}
                </td>
              </tr>
            ) : ciudades.length === 0 ? (
              <tr>
                <td colSpan="4" className="text-center" style={{ padding: "2rem" }}>
                  {totalElements === 0
                    ? "No se encontraron ciudades."
                    : "No hay ciudades en esta página."}
                </td>
              </tr>
            ) : (
              ciudades.map((ciudad) => (
                <tr key={ciudad.id}>
                  <td className="font-bold">{ciudad.id}</td>
                  <td>{ciudad.nombre}</td>
                  <td>{ciudad.nombrePais}</td>
                  {puedeGestionar && (
                    <td>
                      <div className="acciones">
                        <button
                          className="btn-accion btn-editar"
                          title="Editar"
                          onClick={() => handleEditar(ciudad)}
                        >
                          <Pencil size={18} />
                        </button>
                        <button
                          className="btn-accion btn-eliminar"
                          title="Eliminar"
                          onClick={() => handleEliminar(ciudad)}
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
          onPageChange={setPage}
          disabled={cargando}
        />
      </div>

      <ModalCiudad
        key={ciudadEditar ? ciudadEditar.id : "nueva"}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        ciudadEditar={ciudadEditar}
        onGuardado={() => setRefresh((prev) => prev + 1)}
      />
    </div>
  );
}
