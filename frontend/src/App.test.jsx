import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import { obtenerCiudades } from './api/ciudadApi';
import { obtenerPaises } from './api/paisApi';

vi.mock('./api/ciudadApi', () => ({
  obtenerCiudades: vi.fn(),
  eliminarCiudad: vi.fn(),
  guardarCiudad: vi.fn(),
  consultarExistenciaCiudad: vi.fn(),
  consultarUnicidadCiudad: vi.fn(),
}));

vi.mock('./api/paisApi', () => ({
  obtenerPaises: vi.fn(),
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
  obtenerPaises.mockResolvedValue([]);
  obtenerCiudades.mockResolvedValue({
    content: [],
    page: 0,
    size: 10,
    totalElements: 0,
    totalPages: 0,
  });
});

afterEach(() => {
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
