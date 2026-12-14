import { NavLink, Link, useNavigate } from 'react-router-dom';
import { Users, Trophy, MapPin, FileText, Menu, Globe, Building2, UserCheck, ClipboardList, Activity, KeyRound, LogOut, ShieldCheck } from 'lucide-react';
import { useState } from 'react';
import { useAuth } from '../auth/useAuth';
import './Sidebar.css';

export default function Sidebar() {
  const [isOpen, setIsOpen] = useState(true);
  const { usuario, rol, logout, esAdministrador } = useAuth();
  const navigate = useNavigate();

  const menuItems = [
    { path: '/atletas', icon: <Users size={22} />, label: 'Atletas' },
    { path: '/paises', icon: <Globe size={22} />, label: 'Países' },
    { path: '/ciudades', icon: <Building2 size={22} />, label: 'Ciudades' },
    { path: '/competencias', icon: <Trophy size={22} />, label: 'Competencias' },
    { path: '/inscripciones', icon: <ClipboardList size={22} />, label: 'Inscripciones' },
    { path: '/marcas', icon: <Activity size={22} />, label: 'Marcas' },
    { path: '/sedes', icon: <MapPin size={22} />, label: 'Sedes' },
    { path: '/entrenadores', icon: <UserCheck size={22} />, label: 'Entrenadores' },
    { path: '/reportes', icon: <FileText size={22} />, label: 'Reportes' },
  ];

  if (esAdministrador) {
    menuItems.push({
      path: '/usuarios',
      icon: <ShieldCheck size={22} />,
      label: 'Usuarios',
    });
  }

  const handleCerrarSesion = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <aside className={`sidebar ${!isOpen ? 'sidebar--cerrado' : ''}`}>
      {/* Logo / Título */}
      <div className="sidebar__header">
        <Trophy className="text-orange-500" size={28} style={{ color: 'var(--color-primario)' }}/>
        {isOpen && <span className="sidebar__titulo">SportApp</span>}
      </div>

      {/* Menú de Navegación */}
      <nav className="sidebar__nav">
        {menuItems.map((item) => (
          <NavLink
            key={item.path}
            to={item.path}
            className={({ isActive }) =>
              `sidebar__link ${isActive ? 'sidebar__link--activo' : ''}`
            }
          >
            {item.icon}
            {isOpen && <span className="sidebar__texto">{item.label}</span>}
          </NavLink>
        ))}
      </nav>

      {/* Sesión y utilidades */}
      <div className="sidebar__footer">
        {isOpen && (
          <div className="sidebar__usuario">
            <span className="sidebar__usuario-nombre">{usuario}</span>
            <span className="sidebar__usuario-rol">{rol}</span>
          </div>
        )}

        <Link to="/cambiar-clave" className="sidebar__link sidebar__enlace-util">
          <KeyRound size={20} />
          {isOpen && <span className="sidebar__texto">Cambiar contraseña</span>}
        </Link>

        <button onClick={handleCerrarSesion} className="sidebar__toggle sidebar__cerrar">
          <LogOut size={22} />
          {isOpen && <span className="sidebar__texto">Cerrar sesión</span>}
        </button>

        <button onClick={() => setIsOpen(!isOpen)} className="sidebar__toggle">
          <Menu size={22} />
          {isOpen && <span className="sidebar__texto">Ocultar menú</span>}
        </button>
      </div>
    </aside>
  );
}
