import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { I18nProvider } from '../i18n/I18nContext.jsx';
import { CLAVE_IDIOMA } from '../i18n/idiomaActual.js';
import BarraMovil from './BarraMovil.jsx';

function renderizar(props = {}) {
  return render(
    <I18nProvider>
      <BarraMovil menuAbierto={false} onAbrir={vi.fn()} {...props} />
    </I18nProvider>,
  );
}

beforeEach(() => {
  localStorage.clear();
});

describe('BarraMovil', () => {
  it('muestra menú, marca y selector de idioma', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');
    renderizar();

    expect(screen.getByRole('button', { name: 'Abrir menú' })).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Athelon' })).toBeInTheDocument();
    expect(
      screen.getByText('Athelon', { selector: 'span.barra-movil__titulo' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('combobox', { name: 'Idioma' })).toBeInTheDocument();
  });

  it('expone el estado y el control del menú', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');
    renderizar({ menuAbierto: true });

    const boton = screen.getByRole('button', { name: 'Abrir menú' });

    expect(boton).toHaveAttribute('aria-expanded', 'true');
    expect(boton).toHaveAttribute('aria-controls', 'menu-principal');
  });

  it('abre el menú al pulsar el botón', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');
    const onAbrir = vi.fn();
    renderizar({ onAbrir });

    fireEvent.click(screen.getByRole('button', { name: 'Abrir menú' }));

    expect(onAbrir).toHaveBeenCalledTimes(1);
  });

  it('traduce sus controles al cambiar de idioma', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'en');
    renderizar();

    expect(screen.getByRole('button', { name: 'Open menu' })).toBeInTheDocument();
    expect(screen.getByRole('combobox', { name: 'Language' })).toBeInTheDocument();
  });
});
