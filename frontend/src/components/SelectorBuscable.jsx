import { useEffect, useId, useRef, useState } from 'react';
import { Search } from 'lucide-react';
import { useI18n } from '../i18n/useI18n.js';
import './SelectorBuscable.css';

const normalizarOpciones = (datos) => {
  if (Array.isArray(datos?.content)) return datos.content;
  if (Array.isArray(datos)) return datos;
  return [];
};

export default function SelectorBuscable({
  id,
  ariaLabel,
  placeholder = 'Buscar...',
  buscar,
  obtenerClave = (item) => item?.id ?? item?.numId,
  obtenerEtiqueta = (item) => item?.nombre ?? '',
  renderOpcion,
  mensajeCargando = 'Cargando...',
  mensajeError = 'No se pudieron cargar las opciones.',
  mensajeVacio = 'No hay opciones disponibles.',
  mensajeSinResultados = 'No se encontraron coincidencias.',
  textoReintentar = 'Reintentar',
  debounceMs = 300,
  disabled = false,
  className = '',
  onSeleccion,
  onBlur,
}) {
  const { t } = useI18n();
  const idGenerado = useId();
  const idLista = `${id ?? idGenerado}-opciones`;
  const inputRef = useRef(null);

  const [termino, setTermino] = useState('');
  const [opciones, setOpciones] = useState([]);
  const [seleccionado, setSeleccionado] = useState(null);
  const [abierto, setAbierto] = useState(false);
  const [indiceActivo, setIndiceActivo] = useState(-1);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [intento, setIntento] = useState(0);

  useEffect(() => {
    let activo = true;
    const controller = new AbortController();
    const terminoNormalizado = termino.trim();
    const retraso = terminoNormalizado ? debounceMs : 0;

    const timer = setTimeout(async () => {
      setCargando(true);
      setError('');

      try {
        const datos = await buscar({
          busqueda: terminoNormalizado,
          signal: controller.signal,
        });
        if (!activo) return;
        setOpciones(normalizarOpciones(datos));
        setIndiceActivo(-1);
      } catch (err) {
        if (!activo || err?.name === 'AbortError') return;
        setOpciones([]);
        setError(mensajeError);
      } finally {
        if (activo) setCargando(false);
      }
    }, retraso);

    return () => {
      activo = false;
      clearTimeout(timer);
      controller.abort();
    };
  }, [termino, buscar, debounceMs, mensajeError, intento]);

  const seleccionar = (opcion) => {
    setSeleccionado(opcion);
    setTermino('');
    setAbierto(false);
    setIndiceActivo(-1);
    onSeleccion?.(opcion);
  };

  const limpiar = () => {
    setSeleccionado(null);
    setTermino('');
    setIndiceActivo(-1);
    onSeleccion?.(null);
    inputRef.current?.focus();
  };

  const handleChange = (e) => {
    setTermino(e.target.value);
    setAbierto(true);
    setIndiceActivo(-1);
  };

  const handleKeyDown = (e) => {
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      setAbierto(true);
      if (opciones.length > 0) {
        setIndiceActivo((prev) => (prev + 1) % opciones.length);
      }
      return;
    }

    if (e.key === 'ArrowUp') {
      e.preventDefault();
      setAbierto(true);
      if (opciones.length > 0) {
        setIndiceActivo((prev) =>
          prev <= 0 ? opciones.length - 1 : prev - 1,
        );
      }
      return;
    }

    if (e.key === 'Enter' && abierto) {
      if (opciones.length > 0) {
        e.preventDefault();
        const indice = indiceActivo >= 0 ? indiceActivo : 0;
        seleccionar(opciones[indice]);
      }
      return;
    }

    if (e.key === 'Escape') {
      setAbierto(false);
      setIndiceActivo(-1);
    }
  };

  const handleBlur = () => {
    onBlur?.();
    setAbierto(false);
    setIndiceActivo(-1);
  };

  const etiquetaSeleccionada = seleccionado ? obtenerEtiqueta(seleccionado) : '';
  const mostrarOpciones =
    abierto && !cargando && !error && opciones.length > 0;
  const mensajeVacioActual = termino.trim()
    ? mensajeSinResultados
    : mensajeVacio;

  return (
    <div className="selector-buscable">
      {seleccionado && (
        <div className="selector-seleccionado">
          <span>{etiquetaSeleccionada}</span>
          <button
            type="button"
            className="selector-quitar"
            aria-label={t('Quitar selección')}
            onClick={limpiar}
          >
            &times;
          </button>
        </div>
      )}

      <div className="selector-campo">
        <Search className="selector-icono" size={20} aria-hidden="true" />
        <input
          id={id}
          ref={inputRef}
          type="search"
          role="combobox"
          aria-label={t(ariaLabel)}
          aria-autocomplete="list"
          aria-expanded={abierto}
          aria-controls={idLista}
          aria-activedescendant={
            abierto && indiceActivo >= 0
              ? `${idLista}-${indiceActivo}`
              : undefined
          }
          autoComplete="off"
          placeholder={t(placeholder)}
          value={termino}
          onChange={handleChange}
          onFocus={() => setAbierto(true)}
          onBlur={handleBlur}
          onKeyDown={handleKeyDown}
          disabled={disabled}
          className={className}
        />

        {mostrarOpciones && (
          <ul id={idLista} role="listbox" className="selector-opciones">
            {opciones.map((opcion, indice) => (
              <li
                key={obtenerClave(opcion)}
                id={`${idLista}-${indice}`}
                role="option"
                aria-selected={indice === indiceActivo}
                className={
                  indice === indiceActivo ? 'selector-opcion activa' : 'selector-opcion'
                }
                onMouseDown={(e) => e.preventDefault()}
                onClick={() => seleccionar(opcion)}
              >
                {renderOpcion ? renderOpcion(opcion) : obtenerEtiqueta(opcion)}
              </li>
            ))}
          </ul>
        )}
      </div>

      {cargando && (
        <span className="selector-estado">{t(mensajeCargando)}</span>
      )}

      {!cargando && error && (
        <div className="selector-error">
          <span>{t(error)}</span>
          <button
            type="button"
            className="selector-reintentar"
            onClick={() => setIntento((prev) => prev + 1)}
          >
            {t(textoReintentar)}
          </button>
        </div>
      )}

      {!cargando && !error && opciones.length === 0 && (
        <span className="selector-estado">{t(mensajeVacioActual)}</span>
      )}
    </div>
  );
}
