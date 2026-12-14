import { useState, useEffect } from "react";
import { Search, Plus, Eye, Pencil, Trash2, Users } from "lucide-react";
import Swal from "sweetalert2";
import { COLOR_CANCELAR, COLOR_PRIMARIO } from "../utils/tema";
import EstadoVacio from "../components/EstadoVacio";
import { obtenerAtletas, eliminarAtleta } from "../api/atletaApi";
import { useAuth } from "../auth/useAuth";
import "./ListadoAtletas.css";
import ModalAtleta from "../components/ModalAtleta";
import ModalDetallesAtleta from "../components/ModalDetallesAtleta";
import Paginacion from "../components/Paginacion";
import { obtenerPaises } from "../api/paisApi";
import { useI18n } from "../i18n/useI18n.js";

const TAMANO_PAGINA = 10;

export default function ListadoAtletas() {
  const { t } = useI18n();
  const { puedeGestionar } = useAuth();
  const [atletas, setAtletas] = useState([]);
  const [paises, setPaises] = useState([]);
  const [busqueda, setBusqueda] = useState("");
  const [busquedaDebounced, setBusquedaDebounced] = useState("");
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);

  const [isDetallesOpen, setIsDetallesOpen] = useState(false);
  const [atletaDetalles, setAtletaDetalles] = useState(null);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [atletaEditar, setAtletaEditar] = useState(null);

  // Debounce de la búsqueda: al aplicarse, reinicia a la primera página
  useEffect(() => {
    if (busqueda === busquedaDebounced) return undefined;

    const timer = setTimeout(() => {
      setBusquedaDebounced(busqueda);
      setPage(0);
    }, 500); // ms de espera

    return () => clearTimeout(timer); // Limpia el timer si el usuario sigue escribiendo
  }, [busqueda, busquedaDebounced]);

  // Carga de la página actual (con cancelación de respuestas obsoletas)
  useEffect(() => {
    const controller = new AbortController();

    const cargarAtletas = async () => {
      setCargando(true);
      setError("");

      try {
        const data = await obtenerAtletas({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        setAtletas(data.content ?? []);
        setTotalElements(data.totalElements ?? 0);
        setTotalPages(paginas);

        // Si la página quedó fuera de rango (p. ej. tras eliminar), ir a la última
        const ultimaPagina = Math.max(paginas - 1, 0);
        if (page > ultimaPagina) {
          setPage(ultimaPagina);
        }
      } catch (err) {
        if (err.name === "AbortError") return;
        setAtletas([]);
        setTotalElements(0);
        setTotalPages(0);
        setError("No se pudieron cargar los atletas. Verifique que el servidor esté encendido.");
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarAtletas();

    return () => controller.abort();
  }, [page, busquedaDebounced, refresh]);

  // Cargar Países (solo una vez al inicio)
  useEffect(() => {
    const cargarPaises = async () => {
      try {
        const data = await obtenerPaises();
        setPaises(data);
      } catch {
        setPaises([]);
      }
    };
    cargarPaises();
  }, []);

  const handleVer = (atleta) => {
    setAtletaDetalles(atleta);
    setIsDetallesOpen(true);
  };

  const handleNuevo = () => {
    setAtletaEditar(null);
    setIsModalOpen(true);
  };

  const handleEditar = (atleta) => {
    setAtletaEditar(atleta);
    setIsModalOpen(true);
  };

  const handleEliminar = async (id, nombre) => {
    const result = await Swal.fire({
      title: t("¿Estás seguro?"),
      text: t(
        "Eliminarás al atleta {nombre}. Esta acción no se puede deshacer.",
        { nombre },
      ),
      icon: "warning",
      showCancelButton: true,
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
      confirmButtonText: t("Sí, eliminar"),
      cancelButtonText: t("Cancelar"),
    });

    if (result.isConfirmed) {
      try {
        await eliminarAtleta(id);

        Swal.fire(
          t("¡Eliminado!"),
          t("El atleta ha sido borrado."),
          "success",
        );
        setRefresh((prev) => prev + 1);
      } catch (error) {
        // El mensaje de error ya viene limpio desde atletaApi.js
        Swal.fire(t("Atención"), t(error.message), "error");
      }
    }
  };

  return (
    <div>
      {/* Cabecera */}
      <div className="page-header">
        <h1 className="page-title">{t("Gestión de Atletas")}</h1>
        {puedeGestionar && (
          <button className="btn-nuevo" onClick={handleNuevo}>
            <Plus size={20} /> {t("Nuevo Atleta")}
          </button>
        )}
      </div>

      {/* Contenedor de la Tabla */}
      <div className="tabla-card">
        {/* Buscador */}
        <div className="tabla-toolbar">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder={t("Buscar por nombre o país...")}
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>
        </div>

        {/* Tabla */}
        <div className="tabla-scroll">
          <table className="tabla-datos">
          <thead>
            <tr>
              <th>{t("Nombre Completo")}</th>
              <th>{t("ID")}</th>
              <th>{t("Edad")}</th>
              <th>{t("Categoría")}</th>
              <th>{t("País")}</th>
              <th className="text-center">{t("Acciones")}</th>
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td
                  colSpan="6"
                  className="text-center"
                  style={{ padding: "2rem" }}
                >
                  {t("Cargando atletas...")}
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="6"
                  className="text-center tabla-error"
                  style={{ padding: "2rem" }}
                >
                  {t(error)}
                </td>
              </tr>
            ) : atletas.length === 0 ? (
              <EstadoVacio
                colSpan={6}
                icono={Users}
                mensaje="No se encontraron atletas."
              />
            ) : (
              atletas.map((atleta) => (
                <tr key={atleta.numId}>
                  <td className="font-bold">
                    {atleta.nombre} {atleta.apellidos}
                  </td>
                  <td>{atleta.numId}</td>
                  <td>{atleta.edad}</td>
                  <td>
                    <span className="badge">{atleta.categoria}</span>
                  </td>
                  <td>{atleta.pais ? atleta.pais.nombre : "---"}</td>

                  {/* Acciones */}
                  <td>
                    <div className="acciones">
                      <button
                        className="btn-accion btn-ver"
                        title={t("Ver detalles")}
                        onClick={() => handleVer(atleta)}
                      >
                        <Eye size={18} />
                      </button>
                      {puedeGestionar && (
                        <>
                          <button
                            className="btn-accion btn-editar"
                            title={t("Editar")}
                            onClick={() => handleEditar(atleta)}
                          >
                            <Pencil size={18} />
                          </button>
                          <button
                            onClick={() =>
                              handleEliminar(atleta.numId, atleta.nombre)
                            }
                            className="btn-accion btn-eliminar"
                            title={t("Eliminar")}
                          >
                            <Trash2 size={18} />
                          </button>
                        </>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
          </table>
        </div>

        {/* Paginación */}
        <Paginacion
          page={page}
          size={TAMANO_PAGINA}
          totalElements={totalElements}
          totalPages={totalPages}
          onPageChange={setPage}
          disabled={cargando}
        />
      </div>

      <ModalDetallesAtleta
        isOpen={isDetallesOpen}
        onClose={() => setIsDetallesOpen(false)}
        atleta={atletaDetalles}
      />
      <ModalAtleta
        key={atletaEditar ? atletaEditar.numId : "nuevo"}
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        atletaEditar={atletaEditar}
        paises={paises}
        onGuardado={() => setRefresh((prev) => prev + 1)} // Recarga la tabla
      />
    </div>
  );
}
