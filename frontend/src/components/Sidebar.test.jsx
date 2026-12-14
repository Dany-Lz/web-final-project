import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it } from 'vitest';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';
import { I18nProvider } from '../i18n/I18nContext.jsx';
import { CLAVE_IDIOMA } from '../i18n/idiomaActual.js';
import Sidebar from './Sidebar';

function renderizar({ idioma } = {}) {
  localStorage.setItem(CLAVE_SESION, JSON.stringify({
    token: 'token-1',
    usuario: 'ana',
    correo: 'ana@example.com',
    rol: 'ADMINISTRADOR',
  }));
  if (idioma) {
    localStorage.setItem(CLAVE_IDIOMA, idioma);
  }

  const contenido = (
    <AuthProvider>
      <MemoryRouter initialEntries={['/atletas']}>
        <Sidebar />
        <Routes>
          <Route path="/atletas" element={<div>Inicio</div>} />
          <Route path="/login" element={<div>Pantalla de login</div>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );

  return render(
    idioma ? <I18nProvider>{contenido}</I18nProvider> : contenido,
  );
}

beforeEach(() => {
  localStorage.clear();
});

describe('Sidebar', () => {
  it('muestra la marca Athelon', () => {
    renderizar();

    expect(screen.getByRole('img', { name: 'Athelon' })).toBeInTheDocument();
    expect(
      screen.getByText('Athelon', { selector: 'span.sidebar__titulo' }),
    ).toBeInTheDocument();
    expect(screen.queryByText('SportApp')).not.toBeInTheDocument();
  });

  it('contrae el menú y deja solo el logo de marca', () => {
    renderizar();

    fireEvent.click(screen.getByRole('button', { name: 'Ocultar menú' }));

    expect(
      screen.queryByText('Athelon', { selector: 'span.sidebar__titulo' }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Athelon' })).toBeInTheDocument();
  });

  it('expone el texto completo de los enlaces con title', () => {
    renderizar();

    expect(screen.getByRole('link', { name: 'Atletas' })).toHaveAttribute(
      'title',
      'Atletas',
    );
    expect(
      screen.getByRole('link', { name: 'Cambiar contraseña' }),
    ).toHaveAttribute('title', 'Cambiar contraseña');
  });

  it('muestra el usuario y su rol', () => {
    renderizar();

    expect(screen.getByText('ana')).toBeInTheDocument();
    expect(screen.getByText('ADMINISTRADOR')).toBeInTheDocument();
  });

  it('enlaza al cambio de contraseña', () => {
    renderizar();

    expect(screen.getByRole('link', { name: 'Cambiar contraseña' }))
      .toHaveAttribute('href', '/cambiar-clave');
  });

  it('cierra la sesión y vuelve al login', () => {
    renderizar();

    fireEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }));

    expect(localStorage.getItem(CLAVE_SESION)).toBeNull();
    expect(screen.getByText('Pantalla de login')).toBeInTheDocument();
  });

  it('traduce el menú y muestra el selector de idioma en el pie', () => {
    renderizar({ idioma: 'en' });

    expect(screen.getByRole('link', { name: 'Athletes' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Reports' })).toBeInTheDocument();
    expect(screen.getByText('Administrator')).toBeInTheDocument();
    expect(
      screen.getByRole('combobox', { name: 'Language' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('button', { name: 'Log out' }),
    ).toBeInTheDocument();
  });
});
