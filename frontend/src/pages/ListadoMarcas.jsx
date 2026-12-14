import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { Pencil, Plus, Search, Trash2 } from 'lucide-react';
import Swal from 'sweetalert2';
import { eliminarMarca, obtenerMarcas } from '../api/marcaApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import './ListadoMarcas.css';
import ModalMarca from '../components/ModalMarca';
import Paginacion from '../components/Paginacion';

const TAMANO_PAGINA = 10;
const MENSAJE_GENERICO = 'No se pudo completar la operación. Intente nuevamente.';

const formatFecha = (fecha) => {
  if (!fecha) return '';
  const [anio, mes, dia] = fecha.split('-');
  return `${dia}/${mes}/${anio}`;
};

const formatValor = (valor, unidad) => {
  if (valor === null || valor === undefined || valor === '') return '—';
  const numero = Number(valor);
  const texto = Number.isFinite(numero)
    ? numero.toFixed(2).replace('.', ',')
    : String(valor);
  return unidad ? `${texto} ${unidad}` : texto;
};

const nombreCompleto = (marca) =>
  [marca?.nombreAtleta, marca?.apellidosAtleta]
    .filter(Boolean)
    .join(' ')
    .trim();

const claseEstado = (estado) => {
  if (estado === 'Programada') return ' badge--programada';
  if (estado === 'En curso') return ' badge--en-curso';
  if (estado === 'Finalizada') return ' badge--finalizada';
  return '';
};

export default function ListadoMarcas() {
  const { puedeGestionar } = useAuth();
  const [marcas, setMarcas] = useState([]);
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced, setBusquedaDebounced] = useState('');
  const [idTipoPrueba, setIdTipoPrueba] = useState('');
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const [tipos, setTipos] = useState([]);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [marcaEditar, setMarcaEditar] = useState(null);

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
    let activo = true;

    const cargarTipos = async () => {
      try {
        const datos = await obtenerTiposPrueba();
        if (activo) setTipos(Array.isArray(datos) ? datos : []);
      } catch {
        if (activo) setTipos([]);
      }
    };

    cargarTipos();

    return () => {
      activo = false;
    };
  }, []);

  useEffect(() => {
    const controller = new AbortController();

    const cargarMarcas = async () => {
      setCargando(true);
      setError('');
      const esMutacion = recargaMutacionRef.current;

      try {
        const data = await obtenerMarcas({
          page,
          size: TAMANO_PAGINA,
          busqueda: busquedaDebounced,
          idTipoPrueba,
          signal: controller.signal,
        });

        if (controller.signal.aborted) return;

        const paginas = data.totalPages ?? 0;
        const contenido = data.content ?? [];
        const total = data.totalElements ?? 0;
        setMarcas(contenido);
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
        setMarcas([]);
        setTotalElements(0);
        setTotalPages(0);
        setError(
          'No se pudieron cargar las marcas. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (!controller.signal.aborted) {
          setCargando(false);
        }
      }
    };

    cargarMarcas();

    return () => controller.abort();
  }, [page, busquedaDebounced, idTipoPrueba, refresh]);

  const solicitarRecarga = () => {
    recargaMutacionRef.current = true;
    setRefresh((prev) => prev + 1);
  };

  const cambiarPagina = (nuevaPagina) => {
    recargaMutacionRef.current = false;
    setPage(nuevaPagina);
  };

  const cambiarFiltro = (e) => {
    recargaMutacionRef.current = false;
    setIdTipoPrueba(e.target.value);
    setPage(0);
  };

  const handleEditar = (marca) => {
    setMarcaEditar(marca);
    setIsModalOpen(true);
  };

  const eliminar = async (marca) => {
    const detalle = [
      `Atleta: ${nombreCompleto(marca)} (${marca.ciAtleta ?? marca.idAtleta})`,
      `Competencia: ${marca.nombreComp}`,
      `Tipo de prueba: ${marca.nombreTipoPrueba} (${marca.unidadMedida})`,
      `Valor: ${formatValor(marca.valorMarca, marca.unidadMedida)}`,
      `Puesto: ${marca.puesto ?? '—'}`,
    ].join('\n');

    const confirmacion = await Swal.fire({
      title: '¿Eliminar marca?',
      text: `${detalle}\n\nEsta acción no se puede deshacer.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: 'Sí, eliminar',
      cancelButtonText: 'Cancelar',
      confirmButtonColor: '#dc2626',
      cancelButtonColor: '#64748b',
    });

    if (!confirmacion.isConfirmed) return;

    try {
      await eliminarMarca(marca.idMarca);
      await Swal.fire(
        '¡Eliminada!',
        'La marca fue eliminada correctamente.',
        'success',
      );
      solicitarRecarga();
    } catch (err) {
      if (err.status === 404) {
        await Swal.fire(
          'Información',
          err.message || 'La marca ya no existe.',
          'info',
        );
        solicitarRecarga();
      } else if (!err.status || err.status >= 500) {
        await Swal.fire('Error', MENSAJE_GENERICO, 'error');
      } else {
        await Swal.fire(
          'Error',
          err.message || 'No se pudo eliminar la marca.',
          'error',
        );
      }
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">Gestión de Marcas</h1>
        {puedeGestionar && (
          <Link className="btn-nuevo" to="/inscripciones">
            <Plus size={20} /> Añadir marca desde Inscripciones
          </Link>
        )}
      </div>

      <div className="tabla-card">
        <div className="tabla-toolbar tabla-toolbar--marcas">
          <div className="buscador-container">
            <Search className="buscador-icono" size={20} />
            <input
              type="text"
              placeholder="Buscar por atleta, CI o competencia..."
              className="buscador-input"
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
            />
          </div>

          <select
            className="filtro-tipo"
            aria-label="Filtrar por tipo de prueba"
            value={idTipoPrueba}
            onChange={cambiarFiltro}
          >
            <option value="">Todos</option>
            {tipos.map((tipo) => (
              <option key={tipo.idTipoPrueba} value={tipo.idTipoPrueba}>
                {tipo.nombre}
              </option>
            ))}
          </select>
        </div>

        <table className="tabla-datos">
          <thead>
            <tr>
              <th>Atleta</th>
              <th>Competencia</th>
              <th>Tipo de prueba</th>
              <th>Valor</th>
              <th>Puesto</th>
              <th>Fecha de registro</th>
              {puedeGestionar && <th className="text-center">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="7" className="text-center" style={{ padding: '2rem' }}>
                  Cargando marcas...
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="7"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {error}
                </td>
              </tr>
            ) : marcas.length === 0 ? (
              <tr>
                <td colSpan="7" className="text-center" style={{ padding: '2rem' }}>
                  {totalElements === 0
                    ? 'No se encontraron marcas'
                    : 'No hay marcas en esta página.'}
                </td>
              </tr>
            ) : (
              marcas.map((marca) => (
                <tr key={marca.idMarca}>
                  <td>
                    <div className="celda-principal">
                      {nombreCompleto(marca)}
                    </div>
                    <div className="celda-secundaria">
                      {marca.ciAtleta ?? marca.idAtleta}
                    </div>
                  </td>
                  <td>
                    <div className="celda-principal">{marca.nombreComp}</div>
                    <span
                      className={`badge${claseEstado(marca.estadoComp)}`}
                    >
                      {marca.estadoComp}
                    </span>
                  </td>
                  <td>
                    <div className="celda-principal">
                      {marca.nombreTipoPrueba}
                    </div>
                    <div className="celda-secundaria">
                      {marca.unidadMedida}
                    </div>
                  </td>
                  <td className="celda-valor">
                    {formatValor(marca.valorMarca, marca.unidadMedida)}
                  </td>
                  <td>{marca.puesto ?? '—'}</td>
                  <td>{formatFecha(marca.fechaRegMarca)}</td>
                  {puedeGestionar && (
                  <td>
                    <div className="acciones">
                      <button
                        className="btn-accion btn-editar"
                        title="Editar"
                        onClick={() => handleEditar(marca)}
                      >
                        <Pencil size={18} />
                      </button>
                      <button
                        className="btn-accion btn-eliminar"
                        title="Eliminar"
                        onClick={() => eliminar(marca)}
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

      {isModalOpen && (
        <ModalMarca
          key={marcaEditar?.idMarca ?? 'nueva'}
          isOpen={isModalOpen}
          onClose={() => setIsModalOpen(false)}
          inscripcion={null}
          marcaEditar={marcaEditar}
          onGuardado={solicitarRecarga}
        />
      )}
    </div>
  );
}
