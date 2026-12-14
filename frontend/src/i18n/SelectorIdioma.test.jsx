import { fireEvent, render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it } from 'vitest';
import { I18nProvider } from './I18nContext.jsx';
import SelectorIdioma from './SelectorIdioma.jsx';
import { CLAVE_IDIOMA } from './idiomaActual.js';

function renderizar() {
  return render(
    <I18nProvider>
      <SelectorIdioma />
    </I18nProvider>,
  );
}

beforeEach(() => {
  localStorage.clear();
  localStorage.setItem(CLAVE_IDIOMA, 'es');
});

describe('SelectorIdioma', () => {
  it('tiene nombre accesible y opciones en español e inglés', () => {
    renderizar();

    const selector = screen.getByRole('combobox', { name: 'Idioma' });
    expect(selector).toHaveValue('es');
    expect(screen.getByRole('option', { name: 'Español' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'English' })).toBeInTheDocument();
  });

  it('cambia de idioma sin recargar y conserva la elección', () => {
    renderizar();

    fireEvent.change(screen.getByRole('combobox', { name: 'Idioma' }), {
      target: { value: 'en' },
    });

    expect(screen.getByRole('combobox', { name: 'Language' })).toHaveValue('en');
    expect(document.documentElement.lang).toBe('en');
    expect(localStorage.getItem(CLAVE_IDIOMA)).toBe('en');
  });
});
