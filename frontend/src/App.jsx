import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Sidebar from './components/Sidebar';
import NotFound from "./pages/NotFound";
import ListadoAtletas from './pages/ListadoAtletas';
import ListadoPaises from './pages/ListadoPaises';
import ListadoCiudades from './pages/ListadoCiudades';
import ListadoSedes from './pages/ListadoSedes';

function App() {
  return (
    <BrowserRouter>
      <div className="app-container">
        {/* Barra Lateral */}
        <Sidebar />

        {/* Contenido Principal */}
        <main className="main-content">
          <Routes>
            <Route path="/" element={<Navigate to="/atletas" replace />} />
            <Route path="/atletas" element={<ListadoAtletas />} />
            <Route path="/paises" element={<ListadoPaises />} />
            <Route path="/ciudades" element={<ListadoCiudades />} />
            <Route path="/sedes" element={<ListadoSedes />} />
          
            <Route path="*" element={<NotFound />} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  );
}

export default App;