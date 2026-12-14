import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';
import RutaProtegida from './RutaProtegida';

function renderizar({ sesion, roles } = {}) {
  if (sesion) {
    localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
  }

  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/protegida']}>
        <Routes>
          <Route path="/login" element={<div>Pantalla de login</div>} />
          <Route path="/acceso-denegado" element={<div>Acceso denegado</div>} />
          <Route
            path="/protegida"
            element={(
              <RutaProtegida roles={roles}>
                <div>Contenido protegido</div>
              </RutaProtegida>
            )}
          />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  );
}

beforeEach(() => {
  localStorage.clear();
});

describe('RutaProtegida', () => {
  it('redirige al login cuando no hay sesión', () => {
    renderizar();

    expect(screen.getByText('Pantalla de login')).toBeInTheDocument();
  });

  it('redirige a acceso denegado cuando el rol no está permitido', () => {
    renderizar({
      sesion: { token: 't', usuario: 'ana', rol: 'CONSULTOR' },
      roles: ['ADMINISTRADOR'],
    });

    expect(screen.getByText('Acceso denegado')).toBeInTheDocument();
  });

  it('muestra el contenido cuando el rol está permitido', () => {
    renderizar({
      sesion: { token: 't', usuario: 'ana', rol: 'ADMINISTRADOR' },
      roles: ['ADMINISTRADOR'],
    });

    expect(screen.getByText('Contenido protegido')).toBeInTheDocument();
  });

  it('muestra el contenido autenticado sin restricción de roles', () => {
    renderizar({
      sesion: { token: 't', usuario: 'ana', rol: 'ORGANIZADOR' },
    });

    expect(screen.getByText('Contenido protegido')).toBeInTheDocument();
  });
});
