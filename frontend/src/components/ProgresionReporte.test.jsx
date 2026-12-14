import { act, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { obtenerAtletas } from '../api/atletaApi';
import { obtenerProgresion } from '../api/reporteApi';
import { obtenerTiposPrueba } from '../api/tipoPruebaApi';
import { generarPdfProgresion } from '../utils/pdfReportes';
import ProgresionReporte from './ProgresionReporte';

vi.mock('../api/atletaApi', () => ({
  obtenerAtletas: vi.fn(),
}));

vi.mock('../api/tipoPruebaApi', () => ({
  obtenerTiposPrueba: vi.fn(),
}));

vi.mock('../api/reporteApi', () => ({
  obtenerProgresion: vi.fn(),
}));

vi.mock('../utils/pdfReportes', () => ({
  generarPdfProgresion: vi.fn(),
}));

vi.mock('sweetalert2', () => ({
  default: { fire: vi.fn() },
}));

const ana = {
  numId: '97010100456',
  nombre: 'Ana',
  apellidos: 'Martínez Sánchez',
  ci: '97010100456',
};

const tipos = [
  { idTipoPrueba: 1, nombre: '100m planos', unidadMedida: 'segundos' },
  { idTipoPrueba: 2, nombre: 'Salto largo', unidadMedida: 'metros' },
];

const progresion = {
  idAtleta: '97010100456',
  nombreAtleta: 'Ana',
  apellidosAtleta: 'Martínez Sánchez',
  ciAtleta: '97010100456',
  idTipoPrueba: 1,
  nombrePrueba: '100m planos',
  unidadMedida: 'segundos',
  marcas: [
    {
      idMarca: 'M010',
      idComp: 'C006',
      nombreComp: 'Campeonato Mundial',
      fechaInicioComp: '2024-01-15',
      fechaRegMarca: '2024-01-16',
      valorMarca: 9.8,
      puesto: 2,
      variacion: null,
      tendencia: 'Primera marca',
    },
    {
      idMarca: 'M020',
      idComp: 'C007',
      nombreComp: 'Copa Panamericana',
      fechaInicioComp: '2026-12-12',
      fechaRegMarca: '2026-12-15',
      valorMarca: 9.7,
      puesto: null,
      variacion: -0.1,
      tendencia: 'Mejora',
    },
  ],
};

const seleccionarAtleta = async (usuario) => {
  await usuario.click(screen.getByRole('combobox', { name: 'Buscar atleta' }));
  await usuario.click(
    await screen.findByRole('option', {
      name: 'Ana Martínez Sánchez — 97010100456',
    }),
  );
};

const selectorTipo = () => screen.getByLabelText('Tipo de prueba');
const botonPdf = () => screen.getByRole('button', { name: 'Descargar PDF' });

describe('ProgresionReporte', () => {
  beforeEach(() => {
    vi.resetAllMocks();
    obtenerAtletas.mockResolvedValue({
      content: [ana],
      page: 0,
      size: 8,
      totalElements: 1,
      totalPages: 1,
    });
    obtenerTiposPrueba.mockResolvedValue(tipos);
    obtenerProgresion.mockResolvedValue(progresion);
  });

  it('exige atleta y prueba antes de consultar', async () => {
    render(<ProgresionReporte />);

    expect(
      await screen.findByText(
        'Seleccione un atleta y una prueba para ver la progresión.',
      ),
    ).toBeInTheDocument();
    expect(obtenerProgresion).not.toHaveBeenCalled();
    expect(
      await screen.findByRole('option', { name: '100m planos (segundos)' }),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('consulta al elegir atleta y prueba y muestra la tabla completa', async () => {
    const usuario = userEvent.setup();
    render(<ProgresionReporte />);

    await seleccionarAtleta(usuario);
    fireEvent.change(selectorTipo(), { target: { value: '1' } });

    const fila = (await screen.findAllByText('Campeonato Mundial')).find(
      (nodo) => nodo.tagName === 'TD',
    );
    expect(fila).toBeInTheDocument();
    expect(obtenerProgresion).toHaveBeenCalledWith(
      expect.objectContaining({
        idAtleta: '97010100456',
        idTipoPrueba: '1',
      }),
    );

    expect(
      screen.getByRole('columnheader', { name: 'Fecha de competencia' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Competencia' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Valor' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Unidad' }),
    ).toBeInTheDocument();
    expect(screen.getByRole('columnheader', { name: 'Puesto' })).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Variación' }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole('columnheader', { name: 'Tendencia' }),
    ).toBeInTheDocument();

    const filas = screen.getAllByRole('row');
    expect(filas).toHaveLength(3);
    expect(within(filas[1]).getByText('15/01/2024')).toBeInTheDocument();
    expect(within(filas[1]).getByText('9,80')).toBeInTheDocument();
    expect(within(filas[1]).getByText('2')).toBeInTheDocument();
    expect(within(filas[1]).getByText('—')).toBeInTheDocument();
    expect(within(filas[1]).getByText('Primera marca')).toBeInTheDocument();

    expect(within(filas[2]).getByText('12/12/2026')).toBeInTheDocument();
    expect(within(filas[2]).getByText('Copa Panamericana')).toBeInTheDocument();
    expect(within(filas[2]).getByText('9,70')).toBeInTheDocument();
    expect(within(filas[2]).getByText('-0,10')).toBeInTheDocument();
    expect(within(filas[2]).getByText('Mejora')).toBeInTheDocument();
    expect(botonPdf()).toBeEnabled();
  });

  it('busca atletas por el texto ingresado', async () => {
    const usuario = userEvent.setup();
    render(<ProgresionReporte />);

    await usuario.type(screen.getByRole('combobox', { name: 'Buscar atleta' }), 'Ana');

    await waitFor(() =>
      expect(obtenerAtletas).toHaveBeenCalledWith(
        expect.objectContaining({ busqueda: 'Ana' }),
      ),
    );
  });

  it('avisa cuando no hay tipos de prueba y deshabilita el PDF', async () => {
    obtenerTiposPrueba.mockResolvedValue([]);

    render(<ProgresionReporte />);

    expect(
      await screen.findByText('No hay tipos de prueba disponibles.'),
    ).toBeInTheDocument();
    expect(selectorTipo()).toBeDisabled();
    expect(
      screen.queryByText('Seleccione un atleta y una prueba para ver la progresión.'),
    ).not.toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('avisa cuando no hay atletas disponibles', async () => {
    obtenerAtletas.mockResolvedValue({ content: [], totalElements: 0 });

    render(<ProgresionReporte />);

    expect(await screen.findByText('No hay atletas disponibles.')).toBeInTheDocument();
    expect(obtenerProgresion).not.toHaveBeenCalled();
    expect(botonPdf()).toBeDisabled();
  });

  it('muestra el mensaje de vacío cuando el atleta no tiene marcas', async () => {
    obtenerProgresion.mockResolvedValue({ ...progresion, marcas: [] });
    const usuario = userEvent.setup();
    render(<ProgresionReporte />);

    await seleccionarAtleta(usuario);
    fireEvent.change(selectorTipo(), { target: { value: '1' } });

    expect(
      await screen.findByText('No hay marcas registradas para este atleta y prueba.'),
    ).toBeInTheDocument();
    expect(botonPdf()).toBeDisabled();
  });

  it('muestra el error, permite reintentar y recupera la progresión', async () => {
    obtenerProgresion
      .mockRejectedValueOnce(new Error('caído'))
      .mockResolvedValueOnce(progresion);
    const usuario = userEvent.setup();
    render(<ProgresionReporte />);

    await seleccionarAtleta(usuario);
    fireEvent.change(selectorTipo(), { target: { value: '1' } });

    expect(
      await screen.findByText(
        'No se pudo cargar la progresión. Verifique que el servidor esté encendido.',
      ),
    ).toBeInTheDocument();

    await usuario.click(screen.getByRole('button', { name: 'Reintentar' }));

    expect(await screen.findByText('Campeonato Mundial')).toBeInTheDocument();
    expect(obtenerProgresion).toHaveBeenCalledTimes(2);
    expect(botonPdf()).toBeEnabled();
  });

  it('ignora la respuesta obsoleta al cambiar de prueba', async () => {
    let resolverPrimera;
    obtenerProgresion
      .mockImplementationOnce(
        () => new Promise((resolve) => {
          resolverPrimera = resolve;
        }),
      )
      .mockResolvedValueOnce({ ...progresion, marcas: [progresion.marcas[1]] });

    const usuario = userEvent.setup();
    render(<ProgresionReporte />);
    await seleccionarAtleta(usuario);
    fireEvent.change(selectorTipo(), { target: { value: '1' } });
    await waitFor(() => expect(obtenerProgresion).toHaveBeenCalledTimes(1));

    fireEvent.change(selectorTipo(), { target: { value: '2' } });
    expect(await screen.findByText('Copa Panamericana')).toBeInTheDocument();

    await act(async () => {
      resolverPrimera({ ...progresion, marcas: [progresion.marcas[0]] });
    });

    expect(screen.queryByText('Campeonato Mundial')).not.toBeInTheDocument();
    expect(screen.getByText('Copa Panamericana')).toBeInTheDocument();
  });

  it('genera el PDF con la progresión filtrada', async () => {
    const usuario = userEvent.setup();
    render(<ProgresionReporte />);

    await seleccionarAtleta(usuario);
    fireEvent.change(selectorTipo(), { target: { value: '1' } });
    await screen.findAllByText('Campeonato Mundial');

    await usuario.click(botonPdf());

    expect(generarPdfProgresion).toHaveBeenCalledWith({ progresion });
  });
});
