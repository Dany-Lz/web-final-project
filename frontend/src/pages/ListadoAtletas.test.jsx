import { screen, fireEvent, waitFor, act } from '@testing-library/react';
import { renderConSesion } from '../test/renderConSesion';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import Swal from 'sweetalert2';
import { obtenerAtletas, eliminarAtleta } from '../api/atletaApi';
import { obtenerPaises } from '../api/paisApi';
import ListadoAtletas from './ListadoAtletas';

vi.mock('../api/atletaApi', () => ({
  obtenerAtletas: vi.fn(),
  eliminarAtleta: vi.fn(),
  guardarAtleta: vi.fn(),
  consultarExistenciaAtleta: vi.fn(),
}));

vi.mock('../api/paisApi', () => ({
  obtenerPaises: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const atletaA = {
  numId: '00000000001',
  nombre: 'Ana',
  apellidos: 'Alfa',
  edad: 30,
  categoria: 'Amateur',
  pais: { nombre: 'Cuba' },
};

const atletaB = {
  numId: '00000000002',
  nombre: 'Beto',
  apellidos: 'Beta',
  edad: 28,
  categoria: 'Profesional',
  pais: { nombre: 'México' },
};

const pagina = (content, page, totalElements, totalPages) => ({
  content,
  page,
  size: 10,
  totalElements,
  totalPages,
});

beforeEach(() => {
  vi.resetAllMocks();
  obtenerPaises.mockResolvedValue([]);
  Swal.fire.mockResolvedValue({ isConfirmed: true });
});

describe('ListadoAtletas', () => {
  it('carga la primera página con 10 registros y muestra el rango', async () => {
    obtenerAtletas.mockResolvedValue(pagina([atletaA], 0, 1, 1));

    renderConSesion(<ListadoAtletas />);

    expect(await screen.findByText('Ana Alfa')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 1–1 de 1')).toBeInTheDocument();
    expect(obtenerAtletas).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, busqueda: '' }),
    );
  });

  it('muestra el estado vacío cuando no hay resultados', async () => {
    obtenerAtletas.mockResolvedValue(pagina([], 0, 0, 0));

    renderConSesion(<ListadoAtletas />);

    expect(await screen.findByText('No se encontraron atletas.')).toBeInTheDocument();
    expect(screen.getByText('Mostrando 0–0 de 0')).toBeInTheDocument();
  });

  it('muestra un error distinto del estado vacío', async () => {
    obtenerAtletas.mockRejectedValue(new Error('fallo de red'));

    renderConSesion(<ListadoAtletas />);

    expect(
      await screen.findByText(
        'No se pudieron cargar los atletas. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(screen.queryByText('No se encontraron atletas.')).not.toBeInTheDocument();
  });

  it('navega a otra página y conserva la búsqueda', async () => {
    obtenerAtletas
      .mockResolvedValueOnce(pagina([atletaA], 0, 20, 2))
      .mockResolvedValueOnce(pagina([atletaB], 1, 20, 2));

    renderConSesion(<ListadoAtletas />);
    await screen.findByText('Ana Alfa');

    fireEvent.click(screen.getByRole('button', { name: '2' }));

    expect(await screen.findByText('Beto Beta')).toBeInTheDocument();
    expect(obtenerAtletas).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 1, busqueda: '' }),
    );
  });

  it('reinicia a la página 0 al aplicar la búsqueda', async () => {
    obtenerAtletas
      .mockResolvedValueOnce(pagina([atletaA], 0, 30, 3))
      .mockResolvedValueOnce(pagina([atletaB], 2, 30, 3))
      .mockResolvedValueOnce(pagina([atletaA], 0, 1, 1));

    renderConSesion(<ListadoAtletas />);
    await screen.findByText('Ana Alfa');

    fireEvent.click(screen.getByRole('button', { name: '3' }));
    expect(await screen.findByText('Beto Beta')).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText(/Buscar/), { target: { value: 'ana' } });

    await waitFor(
      () =>
        expect(obtenerAtletas).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, busqueda: 'ana' }),
        ),
      { timeout: 2000 },
    );
  });

  it('retrocede a la página anterior al eliminar el último elemento de la última página', async () => {
    obtenerAtletas
      .mockResolvedValueOnce(pagina([atletaA], 0, 2, 2))
      .mockResolvedValueOnce(pagina([atletaB], 1, 2, 2))
      .mockResolvedValueOnce(pagina([], 1, 1, 1))
      .mockResolvedValueOnce(pagina([atletaA], 0, 1, 1));
    eliminarAtleta.mockResolvedValue(true);

    renderConSesion(<ListadoAtletas />);
    await screen.findByText('Ana Alfa');

    fireEvent.click(screen.getByRole('button', { name: '2' }));
    await screen.findByText('Beto Beta');

    fireEvent.click(screen.getByTitle('Eliminar'));

    await waitFor(() => expect(eliminarAtleta).toHaveBeenCalledWith(atletaB.numId));
    await waitFor(
      () => expect(obtenerAtletas).toHaveBeenLastCalledWith(expect.objectContaining({ page: 0 })),
      { timeout: 2000 },
    );
  });

  it('muestra estado de carga y deshabilita los controles', async () => {
    let resolver;
    obtenerAtletas.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolver = resolve;
        }),
    );

    renderConSesion(<ListadoAtletas />);

    expect(screen.getByText('Cargando atletas...')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Página siguiente' })).toBeDisabled();

    await act(async () => {
      resolver(pagina([atletaA], 0, 1, 1));
    });

    expect(await screen.findByText('Ana Alfa')).toBeInTheDocument();
  });

  it('no muestra botones de página fuera del total real', async () => {
    obtenerAtletas.mockResolvedValue(pagina([atletaA], 0, 1, 1));

    renderConSesion(<ListadoAtletas />);
    await screen.findByText('Ana Alfa');

    expect(screen.getByRole('button', { name: '1' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '2' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: '3' })).not.toBeInTheDocument();
  });
});
