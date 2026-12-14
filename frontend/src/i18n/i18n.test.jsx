import { fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  CLAVE_IDIOMA,
  detectarIdioma,
  establecerIdiomaActual,
  guardarIdioma,
  idiomaInicial,
  leerIdiomaGuardado,
} from './idiomaActual.js';
import { interpolar, traducir } from './traducir.js';
import { I18nProvider } from './I18nContext.jsx';
import { useI18n } from './useI18n.js';

function Consumidor() {
  const { idioma, t, cambiarIdioma } = useI18n();
  return (
    <div>
      <span data-testid="idioma">{idioma}</span>
      <span data-testid="texto">{t('Guardar')}</span>
      <button onClick={() => cambiarIdioma('en')}>cambiar</button>
    </div>
  );
}

function SinProveedor() {
  const { idioma, t } = useI18n();
  return (
    <div>
      <span data-testid="idioma">{idioma}</span>
      <span data-testid="texto">{t('Guardar')}</span>
    </div>
  );
}

beforeEach(() => {
  localStorage.clear();
  establecerIdiomaActual('es');
});

afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  localStorage.clear();
});

describe('idiomaActual', () => {
  it('detecta inglés y español según el navegador', () => {
    vi.stubGlobal('navigator', { languages: ['en-US'], language: 'en-US' });
    expect(detectarIdioma()).toBe('en');

    vi.stubGlobal('navigator', { languages: ['fr-FR'], language: 'fr-FR' });
    expect(detectarIdioma()).toBe('es');
  });

  it('lee y guarda solo idiomas válidos', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'en');
    expect(leerIdiomaGuardado()).toBe('en');

    localStorage.setItem(CLAVE_IDIOMA, 'fr');
    expect(leerIdiomaGuardado()).toBeNull();

    guardarIdioma('en');
    expect(localStorage.getItem(CLAVE_IDIOMA)).toBe('en');

    guardarIdioma('fr');
    expect(localStorage.getItem(CLAVE_IDIOMA)).toBe('en');
  });

  it('usa español si el almacenamiento está bloqueado', () => {
    vi.stubGlobal('navigator', { languages: ['en-US'], language: 'en-US' });
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('bloqueado');
    });

    expect(leerIdiomaGuardado()).toBeNull();
    expect(idiomaInicial()).toBe('en');
  });
});

describe('traducir', () => {
  it('traduce textos conocidos y deja el español como respaldo', () => {
    expect(traducir('Guardar', null, 'en')).toBe('Save');
    expect(traducir('Texto sin traducción', null, 'en')).toBe(
      'Texto sin traducción',
    );
    expect(traducir('Guardar', null, 'es')).toBe('Guardar');
  });

  it('interpola parámetros y usa el idioma actual por defecto', () => {
    expect(
      interpolar('Mostrando {inicio}–{fin} de {total}', {
        inicio: 1,
        fin: 10,
        total: 30,
      }),
    ).toBe('Mostrando 1–10 de 30');

    establecerIdiomaActual('en');
    expect(
      traducir('Mostrando {inicio}–{fin} de {total}', {
        inicio: 1,
        fin: 10,
        total: 30,
      }),
    ).toBe('Showing 1–10 of 30');
  });
});

describe('I18nProvider', () => {
  it('inicia en español, cambia sin recargar y persiste el idioma', () => {
    localStorage.setItem(CLAVE_IDIOMA, 'es');

    render(
      <I18nProvider>
        <Consumidor />
      </I18nProvider>,
    );

    expect(screen.getByTestId('idioma')).toHaveTextContent('es');
    expect(screen.getByTestId('texto')).toHaveTextContent('Guardar');

    fireEvent.click(screen.getByRole('button', { name: 'cambiar' }));

    expect(screen.getByTestId('idioma')).toHaveTextContent('en');
    expect(screen.getByTestId('texto')).toHaveTextContent('Save');
    expect(document.documentElement.lang).toBe('en');
    expect(document.title).toBe('Athelon | Competition Management');
    expect(localStorage.getItem(CLAVE_IDIOMA)).toBe('en');
  });

  it('mantiene español e identidad sin proveedor', () => {
    render(<SinProveedor />);

    expect(screen.getByTestId('idioma')).toHaveTextContent('es');
    expect(screen.getByTestId('texto')).toHaveTextContent('Guardar');
  });
});
