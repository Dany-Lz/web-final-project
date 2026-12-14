import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import { obtenerCiudades } from './api/ciudadApi';
import { obtenerEntrenadores } from './api/entrenadorApi';
import { obtenerPaises } from './api/paisApi';
import { obtenerSedes } from './api/sedeApi';
import { obtenerCompetencias } from './api/competenciaApi';
import { obtenerInscripciones } from './api/inscripcionApi';
import { obtenerMarcas } from './api/marcaApi';
import {
  obtenerCompetenciasElegibles,
  obtenerMedallero,
  obtenerPodio,
  obtenerProgresion,
} from './api/reporteApi';

vi.mock('./api/ciudadApi', () => ({
  obtenerCiudades: vi.fn(),
  obtenerTodasLasCiudades: vi.fn(),
  eliminarCiudad: vi.fn(),
  guardarCiudad: vi.fn(),
  consultarExistenciaCiudad: vi.fn(),
  consultarUnicidadCiudad: vi.fn(),
}));

vi.mock('./api/paisApi', () => ({
  obtenerPaises: vi.fn(),
}));

vi.mock('./api/sedeApi', () => ({
  obtenerSedes: vi.fn(),
  obtenerTodasLasSedes: vi.fn(),
  eliminarSede: vi.fn(),
  guardarSede: vi.fn(),
  consultarExistenciaSede: vi.fn(),
  consultarUnicidadSede: vi.fn(),
}));

vi.mock('./api/competenciaApi', () => ({
  obtenerCompetencias: vi.fn(),
  obtenerCompetencia: vi.fn(),
  obtenerTodasLasCompetencias: vi.fn(),
  obtenerCompetenciasProgramadas: vi.fn(),
  guardarCompetencia: vi.fn(),
  cambiarEstadoCompetencia: vi.fn(),
  eliminarCompetencia: vi.fn(),
}));

vi.mock('./api/inscripcionApi', () => ({
  obtenerInscripciones: vi.fn(),
  obtenerInscripcion: vi.fn(),
  guardarInscripcion: vi.fn(),
  eliminarInscripcion: vi.fn(),
}));

vi.mock('./api/marcaApi', () => ({
  obtenerMarcas: vi.fn(),
  obtenerMarca: vi.fn(),
  guardarMarca: vi.fn(),
  eliminarMarca: vi.fn(),
}));

vi.mock('./api/reporteApi', () => ({
  obtenerCompetenciasElegibles: vi.fn(),
  obtenerMedallero: vi.fn(),
  obtenerPodio: vi.fn(),
  obtenerProgresion: vi.fn(),
}));

vi.mock('./api/tipoPruebaApi', () => ({
  obtenerTiposPrueba: vi.fn(),
}));

vi.mock('./api/entrenadorApi', () => ({
  obtenerEntrenadores: vi.fn(),
  obtenerEntrenador: vi.fn(),
  eliminarEntrenador: vi.fn(),
  guardarEntrenador: vi.fn(),
  consultarExistenciaEntrenador: vi.fn(),
}));

vi.mock('./api/atletaApi', () => ({
  obtenerAtletas: vi.fn(),
  eliminarAtleta: vi.fn(),
  guardarAtleta: vi.fn(),
  consultarExistenciaAtleta: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.setItem(
    'sportapp-sesion',
    JSON.stringify({
      token: 'token-de-prueba',
      usuario: 'admin',
      correo: 'admin@example.com',
      rol: 'ADMINISTRADOR',
    }),
  );
  obtenerPaises.mockResolvedValue([]);
  obtenerCiudades.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerSedes.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerEntrenadores.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerCompetencias.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerInscripciones.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerMarcas.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
  obtenerCompetenciasElegibles.mockResolvedValue([]);
  obtenerMedallero.mockResolvedValue([]);
  obtenerPodio.mockResolvedValue([]);
  obtenerProgresion.mockResolvedValue({ marcas: [] });
});

afterEach(() => {
  localStorage.clear();
  window.history.pushState({}, '', '/');
});

describe('Navegación a Ciudades', () => {
  it('el sidebar enlaza a /ciudades y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Ciudades' });
    expect(enlace).toHaveAttribute('href', '/ciudades');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Ciudades' }),
    ).toBeInTheDocument();
    await waitFor(() => expect(window.location.pathname).toBe('/ciudades'));
  });
});

describe('Navegación a Sedes', () => {
  it('el sidebar enlaza a /sedes y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Sedes' });
    expect(enlace).toHaveAttribute('href', '/sedes');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Sedes' }),
    ).toBeInTheDocument();
    expect(obtenerSedes).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10 }),
    );
    await waitFor(() => expect(window.location.pathname).toBe('/sedes'));
  });
});

describe('Navegación a Entrenadores', () => {
  it('el sidebar enlaza a /entrenadores y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Entrenadores' });
    expect(enlace).toHaveAttribute('href', '/entrenadores');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Entrenadores' }),
    ).toBeInTheDocument();
    expect(obtenerEntrenadores).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10 }),
    );
    await waitFor(() => expect(window.location.pathname).toBe('/entrenadores'));
  });
});

describe('Navegación a Competencias', () => {
  it('el sidebar enlaza a /competencias y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Competencias' });
    expect(enlace).toHaveAttribute('href', '/competencias');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Competencias' }),
    ).toBeInTheDocument();
    expect(obtenerCompetencias).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10 }),
    );
    expect(
      screen.getByPlaceholderText('Buscar por nombre, sede o ciudad...'),
    ).toBeInTheDocument();
    await waitFor(() =>
      expect(window.location.pathname).toBe('/competencias'),
    );
  });
});

describe('Navegación a Inscripciones', () => {
  it('el sidebar enlaza a /inscripciones y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Inscripciones' });
    expect(enlace).toHaveAttribute('href', '/inscripciones');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Inscripciones' }),
    ).toBeInTheDocument();
    expect(obtenerInscripciones).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10 }),
    );
    expect(
      screen.getByPlaceholderText('Buscar por atleta o CI...'),
    ).toBeInTheDocument();
    await waitFor(() =>
      expect(window.location.pathname).toBe('/inscripciones'),
    );
  });
});

describe('Navegación a Marcas', () => {
  it('el sidebar enlaza a /marcas y renderiza el listado', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Marcas' });
    expect(enlace).toHaveAttribute('href', '/marcas');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Gestión de Marcas' }),
    ).toBeInTheDocument();
    expect(obtenerMarcas).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10 }),
    );
    expect(
      screen.getByPlaceholderText('Buscar por atleta, CI o competencia...'),
    ).toBeInTheDocument();
    expect(
      await screen.findByText('No se encontraron marcas'),
    ).toBeInTheDocument();
    await waitFor(() => expect(window.location.pathname).toBe('/marcas'));
  });
});

describe('Menú móvil', () => {
  function simularAnchoMovil() {
    window.matchMedia = vi.fn(() => ({
      matches: true,
      media: '(max-width: 767px), (max-width: 1024px) and (max-height: 520px) and (orientation: landscape)',
      addEventListener: vi.fn(),
      removeEventListener: vi.fn(),
    }));
  }

  afterEach(() => {
    delete window.matchMedia;
  });

  it('no muestra la barra móvil en escritorio', () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    expect(
      screen.queryByRole('button', { name: 'Abrir menú' }),
    ).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Atletas' })).toBeInTheDocument();
  });

  it('abre la gaveta, la cierra con el overlay y libera el enlace', () => {
    window.history.pushState({}, '', '/paises');
    simularAnchoMovil();

    const { container } = render(<App />);
    const boton = screen.getByRole('button', { name: 'Abrir menú' });
    const sidebar = container.querySelector('.sidebar');

    expect(boton).toHaveAttribute('aria-expanded', 'false');
    expect(sidebar).not.toHaveClass('sidebar--movil-abierto');
    expect(screen.queryByRole('link', { name: 'Atletas' })).not.toBeInTheDocument();

    fireEvent.click(boton);

    expect(boton).toHaveAttribute('aria-expanded', 'true');
    expect(sidebar).toHaveClass('sidebar--movil-abierto');
    expect(screen.getByRole('link', { name: 'Atletas' })).toBeInTheDocument();

    const overlay = container.querySelector('.menu-overlay');
    expect(overlay).not.toBeNull();
    fireEvent.click(overlay);

    expect(boton).toHaveAttribute('aria-expanded', 'false');
    expect(sidebar).not.toHaveClass('sidebar--movil-abierto');
    expect(container.querySelector('.menu-overlay')).toBeNull();
  });

  it('cierra la gaveta al navegar a otra página', async () => {
    window.history.pushState({}, '', '/paises');
    simularAnchoMovil();

    const { container } = render(<App />);
    fireEvent.click(screen.getByRole('button', { name: 'Abrir menú' }));
    fireEvent.click(screen.getByRole('link', { name: 'Atletas' }));

    expect(container.querySelector('.sidebar')).not.toHaveClass(
      'sidebar--movil-abierto',
    );
    await waitFor(() => expect(window.location.pathname).toBe('/atletas'));
  });
});

describe('Navegación a Reportes', () => {
  it('el sidebar enlaza a /reportes y renderiza la página con sus pestañas', async () => {
    window.history.pushState({}, '', '/paises');

    render(<App />);

    const enlace = screen.getByRole('link', { name: 'Reportes' });
    expect(enlace).toHaveAttribute('href', '/reportes');

    fireEvent.click(enlace);

    expect(
      await screen.findByRole('heading', { name: 'Reportes' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Medallero' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    expect(obtenerMedallero).toHaveBeenCalled();
    await waitFor(() => expect(window.location.pathname).toBe('/reportes'));
  });
});
