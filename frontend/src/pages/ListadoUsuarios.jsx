import { useEffect, useState } from 'react';
import { KeyRound, Plus, Power, ShieldCheck } from 'lucide-react';
import Swal from 'sweetalert2';
import { COLOR_CANCELAR, COLOR_PRIMARIO } from '../utils/tema';
import EstadoVacio from '../components/EstadoVacio';
import {
  cambiarEstado,
  cambiarRol,
  obtenerUsuarios,
} from '../api/usuarioApi';
import { useAuth } from '../auth/useAuth';
import './ListadoAtletas.css';
import ModalUsuario from '../components/ModalUsuario';
import ModalResetClave from '../components/ModalResetClave';
import { useI18n } from '../i18n/useI18n.js';

const ROLES = ['CONSULTOR', 'ORGANIZADOR', 'ADMINISTRADOR'];

export default function ListadoUsuarios() {
  const { t } = useI18n();
  const { usuario: usuarioActual } = useAuth();
  const [usuarios, setUsuarios] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [usuarioReset, setUsuarioReset] = useState(null);

  const [ocupado, setOcupado] = useState(null);

  useEffect(() => {
    let activo = true;

    const cargarUsuarios = async () => {
      setCargando(true);
      setError('');
      try {
        const datos = await obtenerUsuarios();
        if (!activo) return;
        setUsuarios(Array.isArray(datos) ? datos : []);
      } catch (err) {
        if (!activo) return;
        setUsuarios([]);
        setError(
          err.message ||
            'No se pudieron cargar las cuentas. Verifique que el servidor esté encendido.',
        );
      } finally {
        if (activo) setCargando(false);
      }
    };

    cargarUsuarios();

    return () => {
      activo = false;
    };
  }, [refresh]);

  const recargar = () => setRefresh((prev) => prev + 1);

  const esCuentaPropia = (cuenta) =>
    cuenta.usuario?.toLowerCase() === (usuarioActual ?? '').toLowerCase();

  const handleCambiarRol = async (cuenta, nuevoRol) => {
    if (nuevoRol === cuenta.rol) return;
    setOcupado(cuenta.id);
    try {
      await cambiarRol(cuenta.id, nuevoRol);
      await Swal.fire(
        t('¡Actualizado!'),
        t('El rol se actualizó correctamente.'),
        'success',
      );
      recargar();
    } catch (err) {
      await Swal.fire(t('Error'), t(err.message), 'error');
    } finally {
      setOcupado(null);
    }
  };

  const handleCambiarEstado = async (cuenta) => {
    const activar = !cuenta.activo;
    const confirmacion = await Swal.fire({
      title: t(activar ? '¿Activar cuenta?' : '¿Desactivar cuenta?'),
      text: t(
        activar
          ? 'Se permitirá el acceso de {usuario}.'
          : 'Se impedirá el acceso de {usuario}.',
        { usuario: cuenta.usuario },
      ),
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: t(activar ? 'Sí, activar' : 'Sí, desactivar'),
      cancelButtonText: t('Cancelar'),
      confirmButtonColor: COLOR_PRIMARIO,
      cancelButtonColor: COLOR_CANCELAR,
    });

    if (!confirmacion.isConfirmed) return;

    setOcupado(cuenta.id);
    try {
      await cambiarEstado(cuenta.id, activar);
      await Swal.fire(
        t('¡Actualizado!'),
        t(activar ? 'La cuenta quedó activa.' : 'La cuenta quedó inactiva.'),
        'success',
      );
      recargar();
    } catch (err) {
      await Swal.fire(t('Error'), t(err.message), 'error');
    } finally {
      setOcupado(null);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">{t('Gestión de Usuarios')}</h1>
        <button className="btn-nuevo" onClick={() => setIsModalOpen(true)}>
          <Plus size={20} /> {t('Nuevo Usuario')}
        </button>
      </div>

      <div className="tabla-card">
        <div className="tabla-scroll">
          <table className="tabla-datos">
            <thead>
            <tr>
              <th>{t('Usuario')}</th>
              <th>{t('Correo')}</th>
              <th>{t('Rol')}</th>
              <th>{t('Estado')}</th>
              <th className="text-center">{t('Acciones')}</th>
            </tr>
          </thead>
          <tbody>
            {cargando ? (
              <tr>
                <td colSpan="5" className="text-center" style={{ padding: '2rem' }}>
                  {t('Cargando usuarios...')}
                </td>
              </tr>
            ) : error ? (
              <tr>
                <td
                  colSpan="5"
                  className="text-center tabla-error"
                  style={{ padding: '2rem' }}
                >
                  {t(error)}
                </td>
              </tr>
            ) : usuarios.length === 0 ? (
              <EstadoVacio
                colSpan={5}
                icono={ShieldCheck}
                mensaje="No hay cuentas registradas."
              />
            ) : (
              usuarios.map((cuenta) => {
                const propio = esCuentaPropia(cuenta);
                return (
                  <tr key={cuenta.id}>
                    <td className="font-bold">
                      {cuenta.usuario}
                      {propio && (
                        <span className="badge" style={{ marginLeft: '0.5rem' }}>
                          {t('Tú')}
                        </span>
                      )}
                    </td>
                    <td>{cuenta.correo}</td>
                    <td>
                      <select
                        aria-label={t('Rol de {usuario}', {
                          usuario: cuenta.usuario,
                        })}
                        value={cuenta.rol}
                        disabled={ocupado === cuenta.id}
                        onChange={(e) =>
                          handleCambiarRol(cuenta, e.target.value)
                        }
                      >
                        {ROLES.map((rol) => (
                          <option key={rol} value={rol}>
                            {t(rol)}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td>
                      <span
                        className={
                          cuenta.activo
                            ? 'badge badge--completada'
                            : 'badge badge--pendiente'
                        }
                      >
                        {t(cuenta.activo ? 'Activo' : 'Inactivo')}
                      </span>
                    </td>
                    <td>
                      <div className="acciones">
                        <button
                          className="btn-accion btn-editar"
                          title={t('Resetear contraseña')}
                          onClick={() => setUsuarioReset(cuenta)}
                        >
                          <KeyRound size={18} />
                        </button>
                        <button
                          className={`btn-accion ${
                            cuenta.activo ? 'btn-eliminar' : 'btn-ver'
                          }`}
                          title={t(
                            propio
                              ? 'No puedes desactivar tu propia cuenta'
                              : cuenta.activo
                                ? 'Desactivar'
                                : 'Activar',
                          )}
                          disabled={propio || ocupado === cuenta.id}
                          onClick={() => handleCambiarEstado(cuenta)}
                        >
                          <Power size={18} />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
          </table>
        </div>
      </div>

      <ModalUsuario
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onGuardado={recargar}
      />

      <ModalResetClave
        key={usuarioReset?.id ?? 'reset'}
        isOpen={Boolean(usuarioReset)}
        onClose={() => setUsuarioReset(null)}
        usuario={usuarioReset}
        onGuardado={recargar}
      />
    </div>
  );
}
