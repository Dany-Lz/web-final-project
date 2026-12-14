import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { obtenerPodio } from '../api/reporteApi';
import { generarPdfPodio } from '../utils/pdfReportes';
import PodioReporte from './PodioReporte';

vi.mock('../api/reporteApi', () => ({
  obtenerPodio: vi.fn(),
}));

vi.mock('../utils/pdfReportes', () => ({
  generarPdfPodio: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const competencias = [
  {
    idComp: 'C004',
    nombreComp: 'Juegos Nacionales',
    estado: 'En curso',
    fechaInicio: '2024-06-01',
  },
  {
    idComp: 'C006',
    nombreComp: 'Campeonato Mundial',
    estado: 'Finalizada',
    fechaInicio: '2024-01-15',
  },
];

const grupos = [
  {
    idTipoPrueba: 1,
    nombrePrueba: '100m planos',
    unidadMedida: 'segundos',
    marcas: [
      {
        idMarca: 'M002',
        puesto: 1,
        idAtleta: '95051200123',
        nombreAtleta: 'Juan',
        apellidosAtleta: 'Pérez Rodríguez',
        idPais: 'CUB',
        nombrePais: 'Cuba',
        valorMarca: 9.92,
        unidadMedida: 'segundos',
      },
      {
        idMarca: 'M004',
        puesto: 1,
        idAtleta: '98032000234',
        nombreAtleta: 'María',
        apellidosAtleta: 'López Hernández',
        idPais: 'CUB',
        nombrePais: 'Cuba',
        valorMarca: null,
        unidadMedida: 'segundos',
      },
    ],
  },
  {
    idTipoPrueba: 2,
    nombrePrueba: 'Salto largo',
    unidadMedida: 'metros',
    marcas: [
      {
        idMarca: 'M007',
        puesto: 3,
        idAtleta: '98071500890',
        nombreAtleta: 'Sofía',
        apellidosAtleta: 'Ramírez Morales',
        idPais: 'MEX',
        nombrePais: 'México',
        valorMarca: 6.4,
        unidadMedida: 'metros',
      },
    ],
  },
];

const selector = () => screen.getByLabelText('Competencia');
const botonPdf = () => screen.getByRole('button', { name: 'Descargar PDF' });

describe('PodioReporte', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    obtenerPodio.mockResolvedValue(grupos);
  });

  it('pide elegir una competencia y no consulta el reporte', () => {
    render(<PodioReporte competencias={competencias} />);

    expect(
      screen.getByText('Seleccione una competencia para ver el podio.'),
    ).toBeInTheDocument();
    expect(obtenerPodio).not.toHaveBeenCalled();
    expect(botonPdf()).toBeDisabled();
    expect(selector()).toHaveValue('');
  });

  it('avisa cuando no hay competencias elegibles', () => {
    render(<PodioReporte competencias={[]} />);

    expect(
      screen.getByText('No hay competencias disponibles para el podio.'),
    ).toBeInTheDocument();
    expect(obtenerPodio).not.toHaveBeenCalled();
    expect(botonPdf()).toBeDisabled();
  });

  it('consulta al elegir competencia y agrupa por prueba sin recortar empates', async () => {
    render(<PodioReporte competencias={competencias} />);

    expect(
      within(selector()).getByRole('option', { name: 'Juegos Nacionales' }),
    ).toBeInTheDocument();

    fireEvent.change(selector(), { target: { value: 'C004' } });

    expect(
      await screen.findByRole('heading', { name: '100m planos' }),
    ).toBeInTheDocument();
    expect(obtenerPodio).toHaveBeenCalledWith(
      expect.objectContaining({ idComp: 'C004' }),
    );
    expect(
      screen.getByRole('heading', { name: 'Salto largo' }),
    ).toBeInTheDocument();

    const region = screen.getByRole('region', { name: '100m planos' });
    expect(
      within(region).getByRole('columnheader', { name: 'Puesto' }),
    ).toBeInTheDocument();
    expect(
      within(region).getByRole('columnheader', { name: 'Atleta' }),
    ).toBeInTheDocument();
    expect(
      within(region).getByRole('columnheader', { name: 'País' }),
    ).toBeInTheDocument();
    expect(
      within(region).getByRole('columnheader', { name: 'Marca' }),
    ).toBeInTheDocument();
    expect(
      within(region).getByRole('columnheader', { name: 'Unidad' }),
    ).toBeInTheDocument();

    const filas = within(region).getAllByRole('row');
    expect(filas).toHaveLength(3);
    expect(within(filas[1]).getByText('Juan Pérez Rodríguez')).toBeInTheDocument();
    expect(within(filas[1]).getByText('9,92')).toBeInTheDocument();
    expect(within(filas[2]).getByText('María López Hernández')).toBeInTheDocument();
    expect(within(filas[2]).getByText('—')).toBeInTheDocument();
    expect(within(filas[2]).getByText('1')).toBeInTheDocument();

    expect(botonPdf()).toBeEnabled();
  });

  it('muestra el estado de carga y el mensaje de vacío', async () => {
    obtenerPodio.mockReturnValue(new Promise(() => {}));
    const { unmount } = render(<PodioReporte competencias={competencias} />);

    fireEvent.change(selector(), { target: { value: 'C004' } });

    expect(await screen.findByText('Cargando reporte...')).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
    unmount();

    obtenerPodio.mockResolvedValue([]);
    render(<PodioReporte competencias={competencias} />);
    fireEvent.change(selector(), { target: { value: 'C004' } });

    expect(
      await screen.findByText('No hay marcas en el podio para esta competencia.'),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('muestra el error, permite reintentar y recupera el podio', async () => {
    obtenerPodio
      .mockRejectedValueOnce(new Error('caído'))
      .mockResolvedValueOnce(grupos);
    const usuario = userEvent.setup();

    render(<PodioReporte competencias={competencias} />);
    fireEvent.change(selector(), { target: { value: 'C004' } });

    expect(
      await screen.findByText(
        'No se pudo cargar el podio. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();

    await usuario.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(
      await screen.findByRole('heading', { name: '100m planos' }),
    ).toBeInTheDocument();
    expect(obtenerPodio).toHaveBeenCalledTimes(2);
    expect(botonPdf()).toBeEnabled();
  });

  it('genera el PDF con los grupos y la competencia elegida', async () => {
    const usuario = userEvent.setup();
    render(<PodioReporte competencias={competencias} />);

    fireEvent.change(selector(), { target: { value: 'C004' } });
    await screen.findByRole('heading', { name: '100m planos' });

    await usuario.click(botonPdf());

    expect(generarPdfPodio).toHaveBeenCalledWith({
      grupos,
      competencia: competencias[0],
    });
  });
});
