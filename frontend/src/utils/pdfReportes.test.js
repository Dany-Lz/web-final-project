import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const { doc, autoTable } = vi.hoisted(() => {
  const documento = {
    setFont: vi.fn(),
    setFontSize: vi.fn(),
    text: vi.fn(),
    save: vi.fn(),
  };
  return { doc: documento, autoTable: vi.fn() };
});

vi.mock('jspdf', () => ({
  jsPDF: vi.fn(function MockJsPDF() {
    return doc;
  }),
}));

vi.mock('jspdf-autotable', () => ({
  default: autoTable,
}));

const {
  NOMBRE_ARCHIVO_MEDALLERO,
  NOMBRE_ARCHIVO_PODIO,
  NOMBRE_ARCHIVO_PROGRESION,
  generarPdfMedallero,
  generarPdfPodio,
  generarPdfProgresion,
} = await import('./pdfReportes');

const FECHA = new Date(2026, 11, 13, 9, 5);

describe('pdfReportes', () => {
  beforeEach(() => {
    autoTable.mockClear();
    Object.values(doc).forEach((fn) => fn.mockClear());
  });

  afterEach(() => {
    vi.clearAllMocks();
  });

  it('genera el medallero con título, filtro, fecha local y todas las filas', () => {
    generarPdfMedallero({
      medallero: [
        { idPais: 'CUB', nombrePais: 'Cuba', totalMedallas: 4 },
        { idPais: 'MEX', nombrePais: 'México', totalMedallas: 0 },
      ],
      competencia: null,
      fecha: FECHA,
    });

    const textos = doc.text.mock.calls.map(([valor]) => valor);
    expect(textos).toContain('Medallero');
    expect(textos).toContain('Todas las competencias');
    expect(textos).toContain('Generado: 13/12/2026 09:05');

    expect(autoTable).toHaveBeenCalledTimes(1);
    const opciones = autoTable.mock.calls[0][1];
    expect(opciones.head).toEqual([['País', 'Medallas']]);
    expect(opciones.body).toEqual([
      ['Cuba', '4'],
      ['México', '0'],
    ]);
    expect(opciones.showHead).toBe('everyPage');
    expect(typeof opciones.startY).toBe('number');
    expect(doc.save).toHaveBeenCalledWith(NOMBRE_ARCHIVO_MEDALLERO);
  });

  it('genera el podio con el nombre de la competencia, empates y valores ausentes', () => {
    generarPdfPodio({
      competencia: { nombreComp: 'Juegos Nacionales' },
      fecha: FECHA,
      grupos: [
        {
          idTipoPrueba: 1,
          nombrePrueba: '100m planos',
          unidadMedida: 'segundos',
          marcas: [
            {
              idMarca: 'M002',
              puesto: 1,
              nombreAtleta: 'Juan',
              apellidosAtleta: 'Pérez Rodríguez',
              nombrePais: 'Cuba',
              valorMarca: 9.92,
            },
            {
              idMarca: 'M003',
              puesto: 1,
              nombreAtleta: 'María',
              apellidosAtleta: 'López Hernández',
              nombrePais: 'Cuba',
              valorMarca: null,
            },
          ],
        },
      ],
    });

    const textos = doc.text.mock.calls.map(([valor]) => valor);
    expect(textos).toContain('Podio');
    expect(textos).toContain('Juegos Nacionales');

    const opciones = autoTable.mock.calls[0][1];
    expect(opciones.head).toEqual([[
      'Prueba', 'Puesto', 'Atleta', 'País', 'Marca', 'Unidad',
    ]]);
    expect(opciones.body).toEqual([
      ['100m planos', '1', 'Juan Pérez Rodríguez', 'Cuba', '9,92', 'segundos'],
      ['100m planos', '1', 'María López Hernández', 'Cuba', '—', 'segundos'],
    ]);
    expect(opciones.showHead).toBe('everyPage');
    expect(doc.save).toHaveBeenCalledWith(NOMBRE_ARCHIVO_PODIO);
  });

  it('genera la progresión con atleta, prueba, variación y tendencia', () => {
    generarPdfProgresion({
      fecha: FECHA,
      progresion: {
        idAtleta: '95051200123',
        nombreAtleta: 'Juan',
        apellidosAtleta: 'Pérez Rodríguez',
        ciAtleta: '95051200123',
        idTipoPrueba: 1,
        nombrePrueba: '100m planos',
        unidadMedida: 'segundos',
        marcas: [
          {
            idMarca: 'M002',
            idComp: 'C004',
            nombreComp: 'Juegos Nacionales',
            fechaInicioComp: '2024-06-01',
            fechaRegMarca: '2024-06-04',
            valorMarca: 9.92,
            puesto: 1,
            variacion: null,
            tendencia: 'Primera marca',
          },
          {
            idMarca: 'M020',
            idComp: 'C007',
            nombreComp: 'Copa Panamericana',
            fechaInicioComp: '2026-12-12',
            fechaRegMarca: '2026-12-15',
            valorMarca: 9.8,
            puesto: null,
            variacion: -0.12,
            tendencia: 'Mejora',
          },
        ],
      },
    });

    const textos = doc.text.mock.calls.map(([valor]) => valor);
    expect(textos).toContain('Progresión');
    expect(textos).toContain('Atleta: Juan Pérez Rodríguez (95051200123)');
    expect(textos).toContain('Prueba: 100m planos (segundos)');

    const opciones = autoTable.mock.calls[0][1];
    expect(opciones.head).toEqual([[
      'Fecha de competencia',
      'Competencia',
      'Fecha de registro',
      'Marca',
      'Puesto',
      'Variación',
      'Tendencia',
    ]]);
    expect(opciones.body).toEqual([
      ['01/06/2024', 'Juegos Nacionales', '04/06/2024', '9,92', '1', '—', 'Primera marca'],
      ['12/12/2026', 'Copa Panamericana', '15/12/2026', '9,80', '—', '-0,12', 'Mejora'],
    ]);
    expect(opciones.showHead).toBe('everyPage');
    expect(doc.save).toHaveBeenCalledWith(NOMBRE_ARCHIVO_PROGRESION);
  });

  it('genera la progresión sin marcas con filtros y tabla vacía', () => {
    generarPdfProgresion({
      fecha: FECHA,
      progresion: {
        nombreAtleta: 'Ana',
        apellidosAtleta: 'Martínez Sánchez',
        ciAtleta: '97010100456',
        nombrePrueba: 'Salto largo',
        unidadMedida: 'metros',
        marcas: [],
      },
    });

    const opciones = autoTable.mock.calls[0][1];
    expect(opciones.body).toEqual([]);
    const textos = doc.text.mock.calls.map(([valor]) => valor);
    expect(textos).toContain('Atleta: Ana Martínez Sánchez (97010100456)');
    expect(textos).toContain('Prueba: Salto largo (metros)');
  });
});
