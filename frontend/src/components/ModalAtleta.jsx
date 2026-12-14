import { useRef, useState } from "react";
import Swal from "sweetalert2";
import "./ModalAtleta.css";
import { consultarExistenciaAtleta, guardarAtleta } from "../api/atletaApi";
import {
  CATEGORIAS,
  SEXOS,
  normalizarAtleta,
  validarCampo,
  validarFormulario,
} from "../utils/validacionesAtleta";
import { useI18n } from "../i18n/useI18n.js";

const MENSAJE_ID_EXISTENTE = "Ya existe un atleta con este ID.";

const construirEstadoInicial = (atletaEditar) => ({
  numId: atletaEditar?.numId || "",
  nombre: atletaEditar?.nombre || "",
  apellidos: atletaEditar?.apellidos || "",
  fechaNacimiento: atletaEditar?.fechaNacimiento || "",
  sexo: atletaEditar?.sexo || "",
  contacto: atletaEditar?.contacto || "",
  categoria: atletaEditar?.categoria || "",
  idPais: atletaEditar?.pais?.id || "",
});

export default function ModalAtleta({
  isOpen,
  onClose,
  atletaEditar,
  paises,
  onGuardado,
}) {
  const { t } = useI18n();
  const esEdicion = Boolean(atletaEditar);

  // 1. Estado del formulario
  const [formData, setFormData] = useState(() => construirEstadoInicial(atletaEditar));

  // 2. Estado para rastrear qué campos ha tocado el usuario
  const [touched, setTouched] = useState({});

  // 3. Estado del pre-chequeo de existencia del ID
  const [idExistente, setIdExistente] = useState(false);
  const idActualRef = useRef(formData.numId);

  if (!isOpen) return null;

  // 4. Motor de Validaciones
  // Retorna un string con el error, o "" si el campo es válido.
  const getFieldError = (name, value) => {
    // En edición el ID es inmutable: no se valida formato ni duplicados.
    if (name === "numId" && esEdicion) return "";

    const error = validarCampo(name, value);
    if (!error && name === "numId" && idExistente) {
      return MENSAJE_ID_EXISTENTE;
    }
    return error;
  };

  const resultado = validarFormulario(formData, { esEdicion });
  const errores = { ...resultado.errores };
  if (!esEdicion && idExistente && !errores.numId) {
    errores.numId = MENSAJE_ID_EXISTENTE;
  }
  const isFormValid = Object.keys(errores).length === 0;

  // 5. Pre-chequeo de existencia (solo alta y con formato válido)
  const verificarExistencia = async (valor) => {
    if (esEdicion) return;
    if (validarCampo("numId", valor) !== "") {
      setIdExistente(false);
      return;
    }

    const id = String(valor);
    try {
      const existe = await consultarExistenciaAtleta(id);
      if (idActualRef.current === id) setIdExistente(existe);
    } catch {
      // Un fallo de red no bloquea el guardado: el backend decide.
      if (idActualRef.current === id) setIdExistente(false);
    }
  };

  // 6. Manejo de eventos
  const handleChange = (e) => {
    const { name, value } = e.target;
    if (name === "numId") {
      idActualRef.current = value;
      setIdExistente(false);
    }
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleBlur = (e) => {
    const { name, value } = e.target;
    setTouched((prev) => ({ ...prev, [name]: true }));
    if (name === "numId") verificarExistencia(value);
  };

  // 7. Envío del formulario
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

    const normalizado = normalizarAtleta(formData);
    const payload = {
      numId: formData.numId,
      nombre: normalizado.nombre,
      apellidos: normalizado.apellidos,
      fechaNacimiento: formData.fechaNacimiento,
      sexo: normalizado.sexo,
      contacto: normalizado.contacto,
      categoria: normalizado.categoria,
      pais: { id: formData.idPais },
    };

    try {
      await guardarAtleta(payload, esEdicion);
      Swal.fire(
        t("¡Éxito!"),
        t(`Atleta ${esEdicion ? "actualizado" : "creado"} correctamente.`),
        "success",
      );
      onGuardado();
      onClose();
    } catch (error) {
      // El servidor es la autoridad: mostramos su mensaje sin cerrar el modal.
      Swal.fire(t("Error del Servidor"), t(error.message), "error");
    }
  };

  // Componente auxiliar para renderizar los mensajes de error
  const renderError = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    const mostrar = touched[fieldName];
    if (mostrar && error) {
      return <span className="input-error-text">{t(error)}</span>;
    }
    return null;
  };

  // Clase dinámica para pintar el borde rojo si hay error
  const inputClass = (fieldName) => {
    const error = getFieldError(fieldName, formData[fieldName]);
    const mostrar = touched[fieldName];
    return mostrar && error ? "input-with-error" : "";
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content">
        <div className="modal-header">
          <h2>{t(esEdicion ? "Editar Atleta" : "Nuevo Atleta")}</h2>
          <button className="modal-close" onClick={onClose}>
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-form" noValidate>
          {/* ID */}
          <div className="form-group">
            <label>{t("ID / Cédula *")}</label>
            <input
              type="text"
              name="numId"
              value={formData.numId}
              onChange={handleChange}
              onBlur={handleBlur}
              disabled={esEdicion}
              className={inputClass("numId")}
            />
            {renderError("numId")}
          </div>

          <div className="form-row">
            {/* Nombre */}
            <div className="form-group">
              <label>{t("Nombre *")}</label>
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

            {/* Apellidos */}
            <div className="form-group">
              <label>{t("Apellidos *")}</label>
              <input
                type="text"
                name="apellidos"
                value={formData.apellidos}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass("apellidos")}
              />
              {renderError("apellidos")}
            </div>
          </div>

          <div className="form-row">
            {/* Fecha de Nacimiento */}
            <div className="form-group">
              <label>{t("Fecha de Nacimiento *")}</label>
              <input
                type="date"
                name="fechaNacimiento"
                value={formData.fechaNacimiento}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass("fechaNacimiento")}
              />
              {renderError("fechaNacimiento")}
            </div>

            {/* Sexo */}
            <div className="form-group">
              <label>{t("Sexo *")}</label>
              <select
                name="sexo"
                value={formData.sexo}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass("sexo")}
              >
                <option value="">{t("Seleccione sexo")}</option>
                {SEXOS.map((sexo) => (
                  <option key={sexo} value={sexo}>
                    {t(sexo === "M" ? "Masculino" : "Femenino")}
                  </option>
                ))}
              </select>
              {renderError("sexo")}
            </div>
          </div>

          {/* Contacto */}
          <div className="form-group">
            <label>{t("Contacto *")}</label>
            <input
              type="text"
              name="contacto"
              value={formData.contacto}
              onChange={handleChange}
              onBlur={handleBlur}
              className={inputClass("contacto")}
            />
            {renderError("contacto")}
          </div>

          <div className="form-row">
            {/* Categoría */}
            <div className="form-group">
              <label>{t("Categoría *")}</label>
              <select
                name="categoria"
                value={formData.categoria}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass("categoria")}
              >
                <option value="">{t("Seleccione categoría")}</option>
                {CATEGORIAS.map((categoria) => (
                  <option key={categoria} value={categoria}>
                    {categoria}
                  </option>
                ))}
              </select>
              {renderError("categoria")}
            </div>

            {/* País */}
            <div className="form-group">
              <label>{t("País *")}</label>
              <select
                name="idPais"
                value={formData.idPais}
                onChange={handleChange}
                onBlur={handleBlur}
                className={inputClass("idPais")}
              >
                <option value="">{t("Seleccione un país")}</option>
                {paises.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.nombre}
                  </option>
                ))}
              </select>
              {renderError("idPais")}
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-cancelar" onClick={onClose}>
              {t("Cancelar")}
            </button>
            {/* BOTÓN DESHABILITADO SI HAY ERRORES */}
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
