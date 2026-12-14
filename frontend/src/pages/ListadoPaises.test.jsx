import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { eliminarPais, obtenerPaises } from '../api/paisApi';
import { AuthProvider } from '../auth/AuthContext';
import { CLAVE_SESION } from '../auth/sesion';
import { renderConSesion } from '../test/renderConSesion';
import Sidebar from '../components/Sidebar';
import ListadoPaises from './ListadoPaises';

vi.mock('../api/paisApi', () => ({
  obtenerPaises: vi.fn(),
  eliminarPais: vi.fn(),
  guardarPais: vi.fn(),
  consultarExistenciaPais: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const paises = [
  { id: 'CUB', nombre: 'Cuba' },
  { id: 'MEX', nombre: 'México' },
  { id: 'ESP', nombre: 'España' },
];

const titulo = () => screen.getByRole('heading', { name: 'Gestión de Países' });

beforeEach(() => {
  vi.resetAllMocks();
  localStorage.setItem(
    CLAVE_SESION,
    JSON.stringify({
      token: 'token-de-prueba',
      usuario: 'admin',
      correo: 'admin@example.com',
      rol: 'ADMINISTRADOR',
    }),
  );
  obtenerPaises.mockResolvedValue(paises);
  eliminarPais.mockResolvedValue(true);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoPaises — carga y estados', () => {
  it('carga los países y muestra la tabla con ID y nombre', async () => {
    renderConSesion(<ListadoPaises />);

    await screen.findByText('Cuba');

    expect(titulo()).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'ID' })).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Nombre' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Nuevo País' })).toBeInTheDocument();
    expect(screen.getByText('CUB')).toBeInTheDocument();
    expect(screen.getByText('México')).toBeInTheDocument();
  });

  it('muestra el estado vacío cuando no hay países registrados', async () => {
    obtenerPaises.mockResolvedValue([]);

    renderConSesion(<ListadoPaises />);

    expect(await screen.findByText('No hay países registrados.')).toBeInTheDocument();
  });

  it('muestra un error distinto del estado vacío', async () => {
    obtenerPaises.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoPaises />);

    expect(
      await screen.findByText(
        'No se pudieron cargar los países. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('No hay países registrados.')).not.toBeInTheDocument();
  });

  it('filtra localmente por ID y nombre tras el debounce, sin distinguir mayúsculas ni acentos', async () => {
    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    const buscador = screen.getByPlaceholderText('Buscar por ID o nombre...');

    fireEvent.change(buscador, { target: { value: 'mex' } });

    // El input se actualiza al instante, pero el filtro espera el debounce.
    expect(buscador.value).toBe('mex');
    expect(screen.getByText('Cuba')).toBeInTheDocument();

    await waitFor(() => expect(screen.queryByText('Cuba')).not.toBeInTheDocument(), {
      timeout: 2000,
    });
    expect(screen.getByText('México')).toBeInTheDocument();

    fireEvent.change(buscador, { target: { value: 'ESPANA' } });
    expect(screen.getByText('México')).toBeInTheDocument();

    await waitFor(() => expect(screen.queryByText('México')).not.toBeInTheDocument(), {
      timeout: 2000,
    });
    expect(screen.getByText('España')).toBeInTheDocument();

    fireEvent.change(buscador, { target: { value: 'zzz' } });
    expect(screen.getByText('España')).toBeInTheDocument();

    await waitFor(
      () =>
        expect(
          screen.getByText('No se encontraron países con ese criterio.'),
        ).toBeInTheDocument(),
      { timeout: 2000 },
    );
  });
});

describe('ListadoPaises — borrado', () => {
  it('pide confirmación, elimina y recarga el listado', async () => {
    obtenerPaises
      .mockResolvedValueOnce(paises)
      .mockResolvedValueOnce([paises[1], paises[2]]);

    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() => expect(eliminarPais).toHaveBeenCalledWith('CUB'));
    expect(Swal.fire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Estás seguro?',
        showCancelButton: true,
      }),
    );
    await waitFor(() => expect(obtenerPaises).toHaveBeenCalledTimes(2));
    await waitFor(() => expect(screen.queryByText('Cuba')).not.toBeInTheDocument());
    expect(screen.getByText('México')).toBeInTheDocument();
  });

  it('no elimina si el usuario cancela la confirmación', async () => {
    Swal.fire.mockResolvedValue({ isConfirmed: false });

    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() => expect(Swal.fire).toHaveBeenCalled());
    expect(eliminarPais).not.toHaveBeenCalled();
  });

  it('muestra el mensaje del servidor ante dependencias', async () => {
    eliminarPais.mockRejectedValue(
      new Error('No se puede eliminar el país porque tiene atletas asociados.'),
    );

    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    fireEvent.click(screen.getAllByTitle('Eliminar')[0]);

    await waitFor(() =>
      expect(Swal.fire).toHaveBeenCalledWith(
        'Atención',
        'No se puede eliminar el país porque tiene atletas asociados.',
        'error',
      ),
    );
  });
});

describe('ListadoPaises — modal', () => {
  it('abre el modal de alta desde "Nuevo País"', async () => {
    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    fireEvent.click(screen.getByRole('button', { name: 'Nuevo País' }));

    expect(screen.getByRole('heading', { name: 'Nuevo País' })).toBeInTheDocument();
  });

  it('abre el modal de edición con el ID de solo lectura', async () => {
    renderConSesion(<ListadoPaises />);
    await screen.findByText('Cuba');

    fireEvent.click(screen.getAllByTitle('Editar')[0]);

    expect(screen.getByRole('heading', { name: 'Editar País' })).toBeInTheDocument();
    const idInput = document.querySelector('[name="id"]');
    expect(idInput).toBeDisabled();
    expect(idInput.value).toBe('CUB');
  });
});

describe('Navegación', () => {
  it('el menú muestra el enlace a Países', () => {
    render(
      <AuthProvider>
        <MemoryRouter>
          <Sidebar />
        </MemoryRouter>
      </AuthProvider>,
    );

    const enlace = screen.getByRole('link', { name: 'Países' });
    expect(enlace).toHaveAttribute('href', '/paises');
  });
});

describe('ListadoPaises — visibilidad por rol', () => {
  it('oculta las acciones de gestión al CONSULTOR', async () => {
    renderConSesion(<ListadoPaises />, { rol: 'CONSULTOR' });

    await screen.findByText('Cuba');

    expect(
      screen.queryByRole('button', { name: 'Nuevo País' }),
    ).not.toBeInTheDocument();
    expect(
      screen.queryByRole('columnheader', { name: 'Acciones' }),
    ).not.toBeInTheDocument();
    expect(screen.queryByTitle('Editar')).not.toBeInTheDocument();
    expect(screen.queryByTitle('Eliminar')).not.toBeInTheDocument();
  });

  it('muestra las acciones de gestión al ORGANIZADOR', async () => {
    renderConSesion(<ListadoPaises />, { rol: 'ORGANIZADOR' });

    await screen.findByText('Cuba');

    expect(
      screen.getByRole('button', { name: 'Nuevo País' }),
    ).toBeInTheDocument();
    expect(screen.getAllByTitle('Editar').length).toBeGreaterThan(0);
  });
});
