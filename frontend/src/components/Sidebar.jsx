import { NavLink, Link, useNavigate } from 'react-router-dom';
import { Users, Trophy, MapPin, FileText, Menu, Globe, Building2, UserCheck, ClipboardList, Activity, KeyRound, LogOut, ShieldCheck } from 'lucide-react';
import { useState } from 'react';
import { useAuth } from '../auth/useAuth';
import SelectorIdioma from '../i18n/SelectorIdioma.jsx';
import { useI18n } from '../i18n/useI18n.js';
import LogoAthelon from './LogoAthelon';
import './Sidebar.css';

export default function Sidebar({
  esMovil = false,
  abiertoMovil = false,
  onCerrarMovil = () => {},
}) {
  const [isOpen, setIsOpen] = useState(true);
  const { t } = useI18n();
  const { usuario, rol, logout, esAdministrador } = useAuth();
  const navigate = useNavigate();
  const mostrarTexto = esMovil || isOpen;
  const cerrarEnMovil = esMovil ? onCerrarMovil : undefined;
  const etiquetaMenu = t(
    esMovil ? 'Cerrar menú' : isOpen ? 'Ocultar menú' : 'Mostrar menú',
  );
  const clasesSidebar = [
    'sidebar',
    esMovil ? 'sidebar--movil' : '',
    esMovil && abiertoMovil ? 'sidebar--movil-abierto' : '',
    !esMovil && !isOpen ? 'sidebar--cerrado' : '',
  ]
    .filter(Boolean)
    .join(' ');

  const menuItems = [
    { path: '/atletas', icon: <Users size={22} />, label: t('Atletas') },
    { path: '/paises', icon: <Globe size={22} />, label: t('Países') },
    { path: '/ciudades', icon: <Building2 size={22} />, label: t('Ciudades') },
    { path: '/competencias', icon: <Trophy size={22} />, label: t('Competencias') },
    { path: '/inscripciones', icon: <ClipboardList size={22} />, label: t('Inscripciones') },
    { path: '/marcas', icon: <Activity size={22} />, label: t('Marcas') },
    { path: '/sedes', icon: <MapPin size={22} />, label: t('Sedes') },
    { path: '/entrenadores', icon: <UserCheck size={22} />, label: t('Entrenadores') },
    { path: '/reportes', icon: <FileText size={22} />, label: t('Reportes') },
  ];

  if (esAdministrador) {
    menuItems.push({
      path: '/usuarios',
      icon: <ShieldCheck size={22} />,
      label: t('Usuarios'),
    });
  }

  const handleCerrarSesion = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <aside
      id="menu-principal"
      className={clasesSidebar}
      aria-hidden={esMovil && !abiertoMovil ? 'true' : undefined}
    >
      {/* Logo / Título */}
      <div className="sidebar__header">
        <LogoAthelon size={28} title="Athelon" />
        {mostrarTexto && <span className="sidebar__titulo">Athelon</span>}
      </div>

      {/* Menú de Navegación */}
      <nav className="sidebar__nav">
        {menuItems.map((item) => (
          <NavLink
            key={item.path}
            to={item.path}
            title={item.label}
            aria-label={item.label}
            onClick={cerrarEnMovil}
            className={({ isActive }) =>
              `sidebar__link ${isActive ? 'sidebar__link--activo' : ''}`
            }
          >
            {item.icon}
            {mostrarTexto && <span className="sidebar__texto">{item.label}</span>}
          </NavLink>
        ))}
      </nav>

      {/* Sesión y utilidades */}
      <div className="sidebar__footer">
        {mostrarTexto && (
          <>
            <div className="sidebar__usuario">
              <span className="sidebar__usuario-nombre">{usuario}</span>
              <span className="sidebar__usuario-rol">{t(rol)}</span>
            </div>
            <div className="sidebar__idioma">
              <SelectorIdioma className="selector-idioma--sidebar" />
            </div>
          </>
        )}

        <Link
          to="/cambiar-clave"
          className="sidebar__link sidebar__enlace-util"
          title={t('Cambiar contraseña')}
          aria-label={t('Cambiar contraseña')}
          onClick={cerrarEnMovil}
        >
          <KeyRound size={20} />
          {mostrarTexto && (
            <span className="sidebar__texto">{t('Cambiar contraseña')}</span>
          )}
        </Link>

        <button
          onClick={handleCerrarSesion}
          className="sidebar__toggle sidebar__cerrar"
          title={t('Cerrar sesión')}
          aria-label={t('Cerrar sesión')}
        >
          <LogOut size={22} />
          {mostrarTexto && (
            <span className="sidebar__texto">{t('Cerrar sesión')}</span>
          )}
        </button>

        <button
          onClick={esMovil ? onCerrarMovil : () => setIsOpen(!isOpen)}
          className="sidebar__toggle"
          title={etiquetaMenu}
          aria-label={etiquetaMenu}
        >
          <Menu size={22} />
          {mostrarTexto && (
            <span className="sidebar__texto">{etiquetaMenu}</span>
          )}
        </button>
      </div>
    </aside>
  );
}
