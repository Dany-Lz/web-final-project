import { useEffect, useState } from "react";
import { Search, Plus, Pencil, Trash2, Globe } from "lucide-react";
import Swal from "sweetalert2";
import { COLOR_CANCELAR, COLOR_PRIMARIO } from "../utils/tema";
import EstadoVacio from "../components/EstadoVacio";
import { eliminarPais, obtenerPaises } from "../api/paisApi";
import { useAuth } from "../auth/useAuth";
import { normalizarTexto } from "../utils/textUtils";
import "./ListadoAtletas.css";
import ModalPais from "../components/ModalPais";
import { useI18n } from "../i18n/useI18n.js";

export default function ListadoPaises() {
  const { t } = useI18n();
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
      title: t("¿Estás seguro?"),
      text: t(
        "Eliminarás el país {nombre}. Esta acción no se puede deshacer.",
        { nombre: pais.nombre },
      ),
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
      confirmButtonText: t("Sí, eliminar"),
      cancelButtonText: t("Cancelar"),
    });

    if (!result.isConfirmed) return;

    try {
      await eliminarPais(pais.id);
      Swal.fire(t("¡Eliminado!"), t("El país ha sido borrado."), "success");
      setRefresh((prev) => prev + 1);
    } catch (err) {
      Swal.fire(t("Atención"), t(err.message), "error");
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">{t("Gestión de Países")}</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> {t("Nuevo País")}
          </button>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder={t("Buscar por ID o nombre...")}
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>
        </div>

        <div className="tabla-scroll">
          <table className="tabla-datos">
            <thead>
            <tr>
              <th>{t("ID")}</th>
              <th>{t("Nombre")}</th>
              {puedeGestionar && (
                <th className="text-center">{t("Acciones")}</th>
              )}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="3" className="text-center" style={{ padding: "2rem" }}>
                  {t("Cargando países...")}
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="3"
                  className="text-center tabla-error"
                  style={{ padding: "2rem" }}
                >
                  {t(error)}
                </td>
              </tr>
            ) : paisesFiltrados.length === 0 ? (
              <EstadoVacio
                colSpan={3}
                icono={Globe}
                mensaje={
                  paises.length === 0
                    ? "No hay países registrados."
                    : "No se encontraron países con ese criterio."
                }
              />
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
                          title={t("Editar")}
                          onClick={() => handleEditar(pais)}
                        >
                          <Pencil size={18} />
                        </button>
                        <button
                          className="btn-accion btn-eliminar"
                          title={t("Eliminar")}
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
