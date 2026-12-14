import { useRef, useState } from "react";
import Swal from "sweetalert2";
import "./ModalAtleta.css";
import { consultarExistenciaPais, guardarPais } from "../api/paisApi";
import {
  normalizarPais,
  normalizarTexto,
  validarCampo,
  validarFormulario,
} from "../utils/validacionesPais";
import { useI18n } from "../i18n/useI18n.js";

const MENSAJE_ID_EXISTENTE = "Ya existe un país con este ID.";

const construirEstadoInicial = (paisEditar) => ({
  id: paisEditar?.id || "",
  nombre: paisEditar?.nombre || "",
});

export default function ModalPais({ isOpen, onClose, paisEditar, onGuardado }) {
  const { t } = useI18n();
  const esEdicion = Boolean(paisEditar);

  const [formData, setFormData] = useState(() => construirEstadoInicial(paisEditar));
  const [touched, setTouched] = useState({});
  const [idExistente, setIdExistente] = useState(false);
  const idActualRef = useRef(formData.id);

  if (!isOpen) return null;

  const getFieldError = (name, value) => {
    if (name === "id" && esEdicion) return "";

    const error = validarCampo(name, value, { esEdicion });
    if (!error && name === "id" && idExistente) {
      return MENSAJE_ID_EXISTENTE;
    }
    return error;
  };

  const resultado = validarFormulario(formData, { esEdicion });
  const errores = { ...resultado.errores };
  if (!esEdicion && idExistente && !errores.id) {
    errores.id = MENSAJE_ID_EXISTENTE;
  }
  const isFormValid = Object.keys(errores).length === 0;

  const verificarExistencia = async (valor) => {
    if (esEdicion) return;
    if (validarCampo("id", valor, { esEdicion }) !== "") {
      setIdExistente(false);
      return;
    }

    const id = normalizarTexto(valor).toUpperCase();
    try {
      const existe = await consultarExistenciaPais(id);
      if (idActualRef.current === id) setIdExistente(existe);
    } catch {
      // Un fallo de red no bloquea el guardado: el backend decide.
      if (idActualRef.current === id) setIdExistente(false);
    }
  };

  const handleChange = (e) => {
    const { name, value } = e.target;
    const valorNormalizado = name === "id" ? value.toUpperCase() : value;
    if (name === "id") {
      idActualRef.current = normalizarTexto(valorNormalizado).toUpperCase();
      setIdExistente(false);
    }
    setFormData((prev) => ({ ...prev, [name]: valorNormalizado }));
  };

  const handleBlur = (e) => {
    const { name, value } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));
    if (name === "id") verificarExistencia(value);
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

    const normalizado = normalizarPais(formData);
    const payload = { id: normalizado.id, nombre: normalizado.nombre };

    try {
      await guardarPais(payload, esEdicion);
      Swal.fire(
        t("¡Éxito!"),
        t(`País ${esEdicion ? "actualizado" : "creado"} correctamente.`),
        "success",
      );
      onGuardado();
      onClose();
    } catch (error) {
      // El servidor es la autoridad: mostramos su mensaje sin cerrar el modal.
      Swal.fire(t("Error del Servidor"), t(error.message), "error");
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
          <h2>{t(esEdicion ? "Editar País" : "Nuevo País")}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          <div className="form-group">
            <label>{t("ID del País *")}</label>
            <input
              type="text"
              name="id"
              value={formData.id}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={esEdicion}
              maxLength={3}
              className={inputClass("id")}
            />
            {renderError("id")}
          </div>

          <div className="form-group">
            <label>{t("Nombre del País *")}</label>
            <input
              type="text"
              name="nombre"
              value={formData.nombre}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass("nombre")}
            />
            {renderError("nombre")}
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
