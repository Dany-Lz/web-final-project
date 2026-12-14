import { useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { AuthProvider } from './auth/AuthContext';
import { useAuth } from './auth/useAuth';
import useInactividad from './auth/useInactividad';
import useEsMovil from './hooks/useEsMovil.js';
import Sidebar from './components/Sidebar';
import BarraMovil from './components/BarraMovil';
import RutaProtegida from './components/RutaProtegida';
import AvisoCorreo from './components/AvisoCorreo';
import { useI18n } from './i18n/useI18n.js';
import Login from './pages/Login';
import AccesoDenegado from './pages/AccesoDenegado';
import CambiarClave from './pages/CambiarClave';
import ListadoUsuarios from './pages/ListadoUsuarios';
import NotFound from "./pages/NotFound";
import ListadoAtletas from './pages/ListadoAtletas';
import ListadoPaises from './pages/ListadoPaises';
import ListadoCiudades from './pages/ListadoCiudades';
import ListadoSedes from './pages/ListadoSedes';
import ListadoEntrenadores from './pages/ListadoEntrenadores';
import ListadoCompetencias from './pages/ListadoCompetencias';
import ListadoInscripciones from './pages/ListadoInscripciones';
import ListadoMarcas from './pages/ListadoMarcas';
import Reportes from './pages/Reportes';

function Contenido() {
  const { estaAutenticado, logout } = useAuth();
  const { t } = useI18n();
  const location = useLocation();
  const navigate = useNavigate();
  const esMovil = useEsMovil();
  const [menuMovilAbierto, setMenuMovilAbierto] = useState(false);
  const [rutaAnterior, setRutaAnterior] = useState(location.pathname);

  if (rutaAnterior !== location.pathname) {
    setRutaAnterior(location.pathname);
    setMenuMovilAbierto(false);
  }

  useInactividad({
    activo: estaAutenticado,
    onExpirar: () => {
      logout();
      navigate('/login?sesion=expirada', { replace: true });
    },
  });

  const mostrarSidebar = estaAutenticado && location.pathname !== '/login';
  const conBarraMovil = mostrarSidebar && esMovil;

  return (
    <div className={`app-container ${conBarraMovil ? 'app-container--movil' : ''}`}>
      <AvisoCorreo />
      {conBarraMovil && (
        <BarraMovil
          menuAbierto={menuMovilAbierto}
          onAbrir={() => setMenuMovilAbierto(true)}
        />
      )}
      {conBarraMovil && menuMovilAbierto && (
        <button
          type="button"
          className="menu-overlay"
          aria-label={t('Cerrar menú')}
          onClick={() => setMenuMovilAbierto(false)}
        />
      )}
      {mostrarSidebar && (
        <Sidebar
          esMovil={esMovil}
          abiertoMovil={menuMovilAbierto}
          onCerrarMovil={() => setMenuMovilAbierto(false)}
        />
      )}

      <main className={`main-content ${conBarraMovil ? 'main-content--movil' : ''}`}>
        <div key={location.pathname} className="pagina-animada">
          <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/acceso-denegado" element={<AccesoDenegado />} />
          <Route path="/" element={<Navigate to="/atletas" replace />} />
          <Route path="/atletas" element={<RutaProtegida><ListadoAtletas /></RutaProtegida>} />
          <Route path="/paises" element={<RutaProtegida><ListadoPaises /></RutaProtegida>} />
          <Route path="/ciudades" element={<RutaProtegida><ListadoCiudades /></RutaProtegida>} />
          <Route path="/sedes" element={<RutaProtegida><ListadoSedes /></RutaProtegida>} />
          <Route path="/entrenadores" element={<RutaProtegida><ListadoEntrenadores /></RutaProtegida>} />
          <Route path="/competencias" element={<RutaProtegida><ListadoCompetencias /></RutaProtegida>} />
          <Route path="/inscripciones" element={<RutaProtegida><ListadoInscripciones /></RutaProtegida>} />
          <Route path="/marcas" element={<RutaProtegida><ListadoMarcas /></RutaProtegida>} />
          <Route path="/reportes" element={<RutaProtegida><Reportes /></RutaProtegida>} />
          <Route path="/cambiar-clave" element={<RutaProtegida><CambiarClave /></RutaProtegida>} />
          <Route
            path="/usuarios"
            element={
              <RutaProtegida roles={['ADMINISTRADOR']}>
                <ListadoUsuarios />
              </RutaProtegida>
            }
          />

          <Route path="*" element={<NotFound />} />
        </Routes>
        </div>
      </main>
    </div>
  );
}

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Contenido />
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
