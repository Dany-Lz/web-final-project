import { useEffect, useState } from "react";
import { Search, Plus, Pencil, Trash2 } from "lucide-react";
import Swal from "sweetalert2";
import { eliminarPais, obtenerPaises } from "../api/paisApi";
import { useAuth } from "../auth/useAuth";
import { normalizarTexto } from "../utils/textUtils";
import "./ListadoAtletas.css";
import ModalPais from "../components/ModalPais";

export default function ListadoPaises() {
  const { puedeGestionar } = useAuth();
  const [paises, setPaises] = useState([]);
  const [busqueda, setBusqueda] = useState("");
  const [busquedaDebounced, setBusquedaDebounced] = useState("");
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [paisEditar, setPaisEditar] = useState(null);

  // Debounce de la búsqueda: aplica el filtro 500 ms después de la última pulsación
  useEffect(() => {
    if (busqueda === busquedaDebounced) return undefined;

    const timer = setTimeout(() => {
      setBusquedaDebounced(busqueda);
    }, 500);

    return () => clearTimeout(timer);
  }, [busqueda, busquedaDebounced]);

  useEffect(() => {
    let activo = true;

    const cargarPaises = async () => {
      setCargando(true);
      setError("");

      try {
        const data = await obtenerPaises();
        if (!activo) return;
        setPaises(Array.isArray(data) ? data : []);
      } catch {
        if (!activo) return;
        setPaises([]);
        setError(
          "No se pudieron cargar los países. Verifique que el servidor esté encendido.",
        );
      } finally {
        if (activo) setCargando(false);
      }
    };

    cargarPaises();

    return () => {
      activo = false;
    };
  }, [refresh]);

  const termino = normalizarTexto(busquedaDebounced);
  const paisesFiltrados = termino
    ? paises.filter(
        (pais) =>
          normalizarTexto(pais.id).includes(termino) ||
          normalizarTexto(pais.nombre).includes(termino),
      )
    : paises;

  const handleNuevo = () => {
    setPaisEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (pais) => {
    setPaisEditar(pais);
    setIsModalOpen(true);
  };

  const handleEliminar = async (pais) => {
    const result = await Swal.fire({
      title: "¿Estás seguro?",
      text: `Eliminarás el país ${pais.nombre}. Esta acción no se puede deshacer.`,
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: "#ea580c",
      cancelButtonColor: "#64748b",
      confirmButtonText: "Sí, eliminar",
      cancelButtonText: "Cancelar",
    });

    if (!result.isConfirmed) return;

    try {
      await eliminarPais(pais.id);
      Swal.fire("¡Eliminado!", "El país ha sido borrado.", "success");
      setRefresh((prev) => prev + 1);
    } catch (err) {
      Swal.fire("Atención", err.message, "error");
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Países</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> Nuevo País
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por ID o nombre..."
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
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="3" className="text-center" style={{ padding: "2rem" }}>
                  Cargando países...
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="3"
                  className="text-center tabla-error"
                  style={{ padding: "2rem" }}
                >
                  {error}
                </td>
              </tr>
            ) : paisesFiltrados.length === 0 ? (
              <tr>
                <td colSpan="3" className="text-center" style={{ padding: "2rem" }}>
                  {paises.length === 0
                    ? "No hay países registrados."
                    : "No se encontraron países con ese criterio."}
                </td>
              </tr>
            ) : (
              paisesFiltrados.map((pais) => (
                <tr key={pais.id}>
                  <td className="font-bold">{pais.id}</td>
                  <td>{pais.nombre}</td>
                  {puedeGestionar && (
                    <td>
                      <div className="acciones">
                        <button
                          className="btn-accion btn-editar"
                          title="Editar"
                          onClick={() => handleEditar(pais)}
                        >
                          <Pencil size={18} />
                        </button>
                        <button
                          className="btn-accion btn-eliminar"
                          title="Eliminar"
                          onClick={() => handleEliminar(pais)}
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

      <ModalPais
        key={paisEditar ? paisEditar.id : "nuevo"}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        paisEditar={paisEditar}
        onGuardado={() => setRefresh((prev) => prev + 1)}
      />
    </div>
  );
}
