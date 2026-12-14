import { useEffect, useRef, useState } from "react";
import Swal from "sweetalert2";
import "./ModalAtleta.css";
import {
  consultarExistenciaCiudad,
  consultarUnicidadCiudad,
  guardarCiudad,
} from "../api/ciudadApi";
import { obtenerPaises } from "../api/paisApi";
import {
  normalizarCiudad,
  normalizarTexto,
  validarCampo,
  validarFormulario,
} from "../utils/validacionesCiudad";
import { useI18n } from "../i18n/useI18n.js";

const MENSAJE_ID_EXISTENTE = "Ya existe una ciudad con este ID.";
const MENSAJE_NOMBRE_DUPLICADO =
  "Ya existe una ciudad con ese nombre en el país seleccionado.";
const MENSAJE_ERROR_PAISES = "No se pudieron cargar los países.";

const construirEstadoInicial = (ciudadEditar) => ({
  id: ciudadEditar?.id || "",
  nombre: ciudadEditar?.nombre || "",
  idPais: ciudadEditar?.idPais || ciudadEditar?.pais?.id || "",
});

export default function ModalCiudad({
  isOpen,
  onClose,
  ciudadEditar,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(ciudadEditar);

  const [formData, setFormData] = useState(() =>
    construirEstadoInicial(ciudadEditar),
  );
  const [touched, setTouched] = useState({});
  const [idExistente, setIdExistente] = useState(false);
  const [nombreDuplicado, setNombreDuplicado] = useState("");
  const [verificandoId, setVerificandoId] = useState(false);
  const [verificandoNombre, setVerificandoNombre] = useState(false);

  const [paises, setPaises] = useState([]);
  const [cargandoPaises, setCargandoPaises] = useState(false);
  const [errorPaises, setErrorPaises] = useState("");
  const [intentoPaises, setIntentoPaises] = useState(0);

  const idActualRef = useRef(formData.id);
  const nombreActualRef = useRef(formData.nombre);
  const paisActualRef = useRef(formData.idPais);
  const solicitudIdRef = useRef(0);
  const solicitudNombreRef = useRef(0);

  useEffect(() => {
    if (!isOpen) return undefined;

    let activo = true;

    const cargarPaises = async () => {
      setCargandoPaises(true);
      setErrorPaises("");

      try {
        const data = await obtenerPaises();
        if (!activo) return;
        setPaises(Array.isArray(data) ? data : []);
      } catch {
        if (!activo) return;
        setPaises([]);
        setErrorPaises(MENSAJE_ERROR_PAISES);
      } finally {
        if (activo) setCargandoPaises(false);
      }
    };

    cargarPaises();

    return () => {
      activo = false;
    };
  }, [isOpen, intentoPaises]);

  if (!isOpen) return null;

  const getFieldError = (name, value) => {
    if (name === "id") {
      if (esEdicion) return "";
      const error = validarCampo("id", value, { esEdicion });
      if (!error && idExistente) return MENSAJE_ID_EXISTENTE;
      return error;
    }

    if (name === "nombre") {
      const error = validarCampo("nombre", value);
      return error || nombreDuplicado;
    }

    return validarCampo("idPais", value);
  };

  const resultado = validarFormulario(formData, { esEdicion });
  const errores = { ...resultado.errores };
  if (!esEdicion && idExistente && !errores.id) {
    errores.id = MENSAJE_ID_EXISTENTE;
  }
  if (nombreDuplicado && !errores.nombre) {
    errores.nombre = nombreDuplicado;
  }

  const paisesDisponibles =
    !cargandoPaises && !errorPaises && paises.length > 0;
  const hayPendiente = verificandoId || verificandoNombre;
  const isFormValid =
    Object.keys(errores).length === 0 && !hayPendiente && paisesDisponibles;

  const verificarExistencia = async (valor) => {
    if (esEdicion) return;
    if (validarCampo("id", valor) !== "") {
      setIdExistente(false);
      return;
    }

    const id = normalizarTexto(valor).toUpperCase();
    const solicitud = solicitudIdRef.current + 1;
    solicitudIdRef.current = solicitud;
    setVerificandoId(true);

    try {
      const existe = await consultarExistenciaCiudad(id);
      if (solicitud !== solicitudIdRef.current) return;
      setIdExistente(existe);
    } catch {
      if (solicitud === solicitudIdRef.current) setIdExistente(false);
    } finally {
      if (solicitud === solicitudIdRef.current) setVerificandoId(false);
    }
  };

  const verificarUnicidad = async ({
    nombre = nombreActualRef.current,
    idPais = paisActualRef.current,
  } = {}) => {
    if (
      validarCampo("nombre", nombre) !== "" ||
      validarCampo("idPais", idPais) !== ""
    ) {
      setNombreDuplicado("");
      return;
    }

    const nombreNormalizado = normalizarCiudad({ nombre }).nombre;
    const paisNormalizado = normalizarTexto(idPais).toUpperCase();
    const payload = { nombre: nombreNormalizado, idPais: paisNormalizado };
    if (esEdicion) {
      payload.idExcluir = normalizarTexto(
        ciudadEditar?.id || formData.id,
      ).toUpperCase();
    }

    const solicitud = solicitudNombreRef.current + 1;
    solicitudNombreRef.current = solicitud;
    setVerificandoNombre(true);

    try {
      const data = await consultarUnicidadCiudad(payload);
      if (solicitud !== solicitudNombreRef.current) return;
      if (data?.existe) {
        setNombreDuplicado(MENSAJE_NOMBRE_DUPLICADO);
        setTouched((prev) => ({ ...prev, nombre: true }));
      } else {
        setNombreDuplicado("");
      }
    } catch {
      if (solicitud === solicitudNombreRef.current) setNombreDuplicado("");
    } finally {
      if (solicitud === solicitudNombreRef.current) setVerificandoNombre(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    const valor = name === "id" ? value.toUpperCase() : value;

    if (name === "id") {
      idActualRef.current = normalizarTexto(valor).toUpperCase();
      solicitudIdRef.current += 1;
      setVerificandoId(false);
      setIdExistente(false);
    }

    if (name === "nombre") {
      nombreActualRef.current = valor;
      solicitudNombreRef.current += 1;
      setVerificandoNombre(false);
      setNombreDuplicado("");
    }

    if (name === "idPais") {
      paisActualRef.current = valor;
      solicitudNombreRef.current += 1;
      setVerificandoNombre(false);
      setNombreDuplicado("");
    }

    setFormData((prev) => ({ ...prev, [name]: valor }));

    if (name === "idPais") verificarUnicidad({ idPais: valor });
  };

  const handleBlur = (e) => {
    const { name, value } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));

    if (name === "id") verificarExistencia(value);
    if (name === "nombre") verificarUnicidad({ nombre: value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!isFormValid) {
      const allTouched = Object.keys(formData).reduce(
        (acc, key) => ({ ...acc, [key]: true }),
        {},
      );
      setTouched(allTouched);
      return Swal.fire(
        t("Atención"),
        t("Por favor, corrija los errores en rojo antes de guardar."),
        "warning",
      );
    }

    const normalizado = normalizarCiudad(formData);
    const payload = {
      id: normalizado.id,
      nombre: normalizado.nombre,
      idPais: normalizado.idPais,
    };

    try {
      await guardarCiudad(payload, esEdicion);
      Swal.fire(
        t("¡Éxito!"),
        t(`Ciudad ${esEdicion ? "actualizada" : "creada"} correctamente.`),
        "success",
      );
      onGuardado();
      onClose();
    } catch (error) {
      const mensaje = error?.message || "Ocurrió un error en el servidor.";
      if (/nombre en el país/i.test(mensaje)) {
        setNombreDuplicado(MENSAJE_NOMBRE_DUPLICADO);
        setTouched((prev) => ({ ...prev, nombre: true }));
        return;
      }
      if (/Ya existe una ciudad con el ID/i.test(mensaje)) {
        setIdExistente(true);
        setTouched((prev) => ({ ...prev, id: true }));
        return;
      }
      Swal.fire(t("Error del Servidor"), t(mensaje), "error");
    }
  };

  const renderError = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    if (touched[fieldName] && error) {
      return <span className="input-error-text">{t(error)}</span>;
    }
    return null;
  };

  const inputClass = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    return touched[fieldName] && error ? "input-with-error" : "";
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t(esEdicion ? "Editar Ciudad" : "Nueva Ciudad")}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t("ID de la Ciudad *")}</label>
            <input
              type="text"
              name="id"
              value={formData.id}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={esEdicion}
              maxLength={5}
              className={inputClass("id")}
            />
            {renderError("id")}
            {!esEdicion && verificandoId && (
              <span className="input-error-text">{t("Verificando ID...")}</span>
            )}
          </div>

          <div className="form-group">
            <label>{t("Nombre de la Ciudad *")}</label>
            <input
              type="text"
              name="nombre"
              value={formData.nombre}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass("nombre")}
            />
            {renderError("nombre")}
            {verificandoNombre && (
              <span className="input-error-text">{t("Verificando nombre...")}</span>
            )}
          </div>

          <div className="form-group">
            <label>{t("País *")}</label>
            <select
              name="idPais"
              value={formData.idPais}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={
                cargandoPaises || Boolean(errorPaises) || paises.length === 0
              }
              className={inputClass("idPais")}
            >
              <option value="">{t("Seleccione un país")}</option>
              {paises.map((pais) => (
                <option key={pais.id} value={pais.id}>
                  {pais.nombre}
                </option>
              ))}
            </select>
            {renderError("idPais")}
            {cargandoPaises && (
              <span className="input-error-text">{t("Cargando países...")}</span>
            )}
            {errorPaises && (
              <div>
                <span className="input-error-text">{t(errorPaises)}</span>
                <button
                  type="button"
                  className="btn-cancelar"
                  onClick={() => setIntentoPaises((prev) => prev + 1)}
                >
                  {t("Reintentar")}
                </button>
              </div>
            )}
            {!cargandoPaises && !errorPaises && paises.length === 0 && (
              <span className="input-error-text">
                {t("No hay países disponibles.")}
              </span>
            )}
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-cancelar" onClick={onClose}>
              {t("Cancelar")}
            </button>
            <button
              type="submit"
              className="btn-guardar"
              disabled={!isFormValid}
              style={{
                opacity: isFormValid ? 1 : 0.5,
                cursor: isFormValid ? "pointer" : "not-allowed",
              }}
            >
              {t("Guardar")}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
