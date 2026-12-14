import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { obtenerAtletas } from '../api/atletaApi';
import {
  obtenerCompetenciasElegibles,
  obtenerMedallero,
  obtenerPodio,
  obtenerProgresion,
} from '../api/reporteApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import Reportes from './Reportes';

vi.mock('../api/reporteApi', () => ({
  obtenerCompetenciasElegibles: vi.fn(),
  obtenerMedallero: vi.fn(),
  obtenerPodio: vi.fn(),
  obtenerProgresion: vi.fn(),
}));

vi.mock('../api/atletaApi', () => ({
  obtenerAtletas: vi.fn(),
}));

vi.mock('../api/tipoPruebaApi', () => ({
  obtenerTiposPrueba: vi.fn(),
}));

vi.mock('../utils/pdfReportes', () => ({
  generarPdfMedallero: vi.fn(),
  generarPdfPodio: vi.fn(),
  generarPdfProgresion: vi.fn(),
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

describe('Página Reportes', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    obtenerCompetenciasElegibles.mockResolvedValue(competencias);
    obtenerMedallero.mockResolvedValue([
      { idPais: 'CUB', nombrePais: 'Cuba', totalMedallas: 4 },
    ]);
    obtenerPodio.mockResolvedValue([]);
    obtenerProgresion.mockResolvedValue({ marcas: [] });
    obtenerAtletas.mockResolvedValue({ content: [], totalElements: 0 });
    obtenerTiposPrueba.mockResolvedValue([]);
  });

  it('muestra las pestañas con Medallero activa por defecto', async () => {
    render(<Reportes />);

    expect(screen.getByRole('heading', { name: 'Reportes' })).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Medallero' })).toHaveAttribute(
      'aria-selected',
      'true',
    );
    expect(screen.getByRole('tab', { name: 'Podio' })).toHaveAttribute(
      'aria-selected',
      'false',
    );
    expect(screen.getByRole('tab', { name: 'Progresión' })).toHaveAttribute(
      'aria-selected',
      'false',
    );

    const panel = screen.getByRole('tabpanel', { name: 'Medallero' });
    expect(await within(panel).findByText('Cuba')).toBeInTheDocument();
    expect(
      screen.queryByRole('tabpanel', { name: 'Podio' }),
    ).not.toBeInTheDocument();
  });

  it('cambia de pestaña y conserva filtros y resultados sin repetir la consulta', async () => {
    obtenerMedallero
      .mockResolvedValueOnce([
        { idPais: 'CUB', nombrePais: 'Cuba', totalMedallas: 4 },
      ])
      .mockResolvedValueOnce([
        { idPais: 'MEX', nombrePais: 'México', totalMedallas: 2 },
      ]);
    const usuario = userEvent.setup();

    render(<Reportes />);
    await screen.findByText('Cuba');

    const panelMedallero = screen.getByRole('tabpanel', { name: 'Medallero' });
    fireEvent.change(within(panelMedallero).getByLabelText('Competencia'), {
      target: { value: 'C006' },
    });
    expect(await screen.findByText('México')).toBeInTheDocument();

    await usuario.click(screen.getByRole('tab', { name: 'Podio' }));
    expect(
      screen.getByRole('tabpanel', { name: 'Podio' }),
    ).toBeInTheDocument();
    expect(
      screen.getByText('Seleccione una competencia para ver el podio.'),
    ).toBeInTheDocument();

    await usuario.click(screen.getByRole('tab', { name: 'Medallero' }));

    const panel = screen.getByRole('tabpanel', { name: 'Medallero' });
    expect(within(panel).getByText('México')).toBeInTheDocument();
    expect(within(panel).getByLabelText('Competencia')).toHaveValue('C006');    expect(obtenerMedallero).toHaveBeenCalledTimes(2);
    expect(obtenerCompetenciasElegibles).toHaveBeenCalledTimes(1);
  });

  it('consulta las competencias elegibles una sola vez y permite reintentar', async () => {
    obtenerCompetenciasElegibles
      .mockRejectedValueOnce(new Error('caído'))
      .mockResolvedValueOnce(competencias);

    render(<Reportes />);

    const panel = screen.getByRole('tabpanel', { name: 'Medallero' });
    expect(
      await within(panel).findByText('No se pudieron cargar las competencias.'),
    ).toBeInTheDocument();

    fireEvent.click(within(panel).getByRole('button', { name: 'Reintentar' }));

    await waitFor(() =>
      expect(obtenerCompetenciasElegibles).toHaveBeenCalledTimes(2),
    );
    expect(
      within(panel).getByRole('option', { name: 'Juegos Nacionales' }),
    ).toBeInTheDocument();
  });
});
