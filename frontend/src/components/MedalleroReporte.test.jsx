import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { obtenerMedallero } from '../api/reporteApi';
import { generarPdfMedallero } from '../utils/pdfReportes';
import MedalleroReporte from './MedalleroReporte';

vi.mock('../api/reporteApi', () => ({
  obtenerMedallero: vi.fn(),
}));

vi.mock('../utils/pdfReportes', () => ({
  generarPdfMedallero: vi.fn(),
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

const medalleroTodos = [
  { idPais: 'CUB', nombrePais: 'Cuba', totalMedallas: 4 },
  { idPais: 'MEX', nombrePais: 'México', totalMedallas: 0 },
];

const botonPdf = () => screen.getByRole('button', { name: 'Descargar PDF' });

describe('MedalleroReporte', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    obtenerMedallero.mockResolvedValue(medalleroTodos);
  });

  it('consulta "Todas" al abrir y muestra país y medallas', async () => {
    render(<MedalleroReporte competencias={competencias} />);

    expect(await screen.findByText('Cuba')).toBeInTheDocument();
    expect(obtenerMedallero).toHaveBeenCalledWith(
      expect.objectContaining({ idComp: '' }),
    );

    const filaCuba = screen.getByRole('row', { name: /Cuba/ });
    expect(within(filaCuba).getByText('4')).toBeInTheDocument();
    const filaMexico = screen.getByRole('row', { name: /México/ });
    expect(within(filaMexico).getByText('0')).toBeInTheDocument();

    expect(screen.getByRole('columnheader', { name: 'País' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Medallas' }),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeEnabled();
  });

  it('muestra el estado de carga mientras espera la respuesta', () => {
    obtenerMedallero.mockReturnValue(new Promise(() => {}));

    render(<MedalleroReporte competencias={competencias} />);

    expect(screen.getByText('Cargando reporte...')).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('ofrece "Todas" y las competencias elegibles y recarga al cambiar', async () => {
    obtenerMedallero
      .mockResolvedValueOnce(medalleroTodos)
      .mockResolvedValueOnce([{ idPais: 'MEX', nombrePais: 'México', totalMedallas: 2 }]);

    render(<MedalleroReporte competencias={competencias} />);
    await screen.findByText('Cuba');

    const selector = screen.getByLabelText('Competencia');
    expect(
      within(selector).getByRole('option', { name: 'Todas' }),
    ).toBeInTheDocument();
    expect(
      within(selector).getByRole('option', { name: 'Juegos Nacionales' }),
    ).toBeInTheDocument();
    expect(
      within(selector).getByRole('option', { name: 'Campeonato Mundial' }),
    ).toBeInTheDocument();

    fireEvent.change(selector, { target: { value: 'C006' } });

    expect(await screen.findByText('México')).toBeInTheDocument();
    expect(obtenerMedallero).toHaveBeenLastCalledWith(
      expect.objectContaining({ idComp: 'C006' }),
    );
    expect(screen.queryByText('Cuba')).not.toBeInTheDocument();
  });

  it('muestra el mensaje de vacío y deshabilita el PDF', async () => {
    obtenerMedallero.mockResolvedValue([]);

    render(<MedalleroReporte competencias={competencias} />);

    expect(
      await screen.findByText('No hay países registrados para mostrar en el medallero.'),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('muestra el error, permite reintentar y recupera los datos', async () => {
    obtenerMedallero
      .mockRejectedValueOnce(new Error('caído'))
      .mockResolvedValueOnce(medalleroTodos);
    const usuario = userEvent.setup();

    render(<MedalleroReporte competencias={competencias} />);

    expect(
      await screen.findByText(
        'No se pudo cargar el medallero. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();

    await usuario.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Cuba')).toBeInTheDocument();
    expect(obtenerMedallero).toHaveBeenCalledTimes(2);
    expect(botonPdf()).toBeEnabled();
  });

  it('informa el error de carga de competencias y permite reintentar', async () => {
    const onReintentarCompetencias = vi.fn();

    render(
      <MedalleroReporte
        competencias={competencias}
        errorCompetencias="No se pudieron cargar las competencias."
        onReintentarCompetencias={onReintentarCompetencias}
      />,
    );

    await screen.findByText('Cuba');
    expect(
      screen.getByText('No se pudieron cargar las competencias.'),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(onReintentarCompetencias).toHaveBeenCalledTimes(1);
  });

  it('genera el PDF con las filas y la competencia seleccionada', async () => {
    const usuario = userEvent.setup();
    render(<MedalleroReporte competencias={competencias} />);
    await screen.findByText('Cuba');

    fireEvent.change(screen.getByLabelText('Competencia'), {
      target: { value: 'C004' },
    });
    await waitFor(() =>
      expect(obtenerMedallero).toHaveBeenLastCalledWith(
        expect.objectContaining({ idComp: 'C004' }),
      ),
    );

    await usuario.click(botonPdf());

    expect(generarPdfMedallero).toHaveBeenCalledWith({
      medallero: medalleroTodos,
      competencia: competencias[0],
    });
  });
});
