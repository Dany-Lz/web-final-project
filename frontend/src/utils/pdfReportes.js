import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';
import {
  VALOR_AUSENTE,
  etiquetaAtleta,
  etiquetaCompetencia,
  etiquetaPrueba,
  formatearFecha,
  formatearFechaHora,
  formatearMedallas,
  formatearPuesto,
  formatearValor,
  formatearVariacion,
} from './formatoReportes';

export const NOMBRE_ARCHIVO_MEDALLERO = 'medallero.pdf';
export const NOMBRE_ARCHIVO_PODIO = 'podio.pdf';
export const NOMBRE_ARCHIVO_PROGRESION = 'progresion.pdf';

const MARGEN = 14;
const TITULO_Y = 20;
const FILTROS_Y = 28;
const ALTO_FILTRO = 5;

const texto = (valor) => {
  if (valor === null || valor === undefined) return VALOR_AUSENTE;
  const limpio = String(valor).trim();
  return limpio || VALOR_AUSENTE;
};

const nombreCompleto = (nombre, apellidos) => {
  const completo = `${texto(nombre)} ${texto(apellidos)}`
    .replace(new RegExp(VALOR_AUSENTE, 'g'), '')
    .trim();
  return completo || VALOR_AUSENTE;
};

export const generarPdfReporte = ({
  titulo,
  filtros = [],
  columnas,
  filas,
  nombreArchivo,
  fecha = new Date(),
}) => {
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(16);
  doc.text(titulo, MARGEN, TITULO_Y);

  doc.setFontSize(10);
  let y = FILTROS_Y;
  filtros.forEach((filtro) => {
    doc.text(filtro, MARGEN, y);
    y += ALTO_FILTRO;
  });
  doc.text(`Generado: ${formatearFechaHora(fecha)}`, MARGEN, y);
  y += ALTO_FILTRO;

  autoTable(doc, {
    head: [columnas],
    body: filas,
    startY: y,
    margin: { left: MARGEN, right: MARGEN },
    styles: { fontSize: 9, cellPadding: 2 },
    headStyles: { fillColor: [41, 128, 185], textColor: 255, fontStyle: 'bold' },
    showHead: 'everyPage',
  });

  doc.save(nombreArchivo);
  return doc;
};

export const generarPdfMedallero = ({
  medallero = [],
  competencia = null,
  fecha = new Date(),
} = {}) => {
  return generarPdfReporte({
    titulo: 'Medallero',
    filtros: [etiquetaCompetencia(competencia)],
    columnas: ['País', 'Medallas'],
    filas: medallero.map((fila) => [
      texto(fila.nombrePais),
      formatearMedallas(fila.totalMedallas),
    ]),
    nombreArchivo: NOMBRE_ARCHIVO_MEDALLERO,
    fecha,
  });
};

export const generarPdfPodio = ({
  grupos = [],
  competencia = null,
  fecha = new Date(),
} = {}) => {
  const filas = [];
  grupos.forEach((grupo) => {
    (grupo.marcas ?? []).forEach((marca) => {
      filas.push([
        texto(grupo.nombrePrueba),
        formatearPuesto(marca.puesto),
        nombreCompleto(marca.nombreAtleta, marca.apellidosAtleta),
        texto(marca.nombrePais),
        formatearValor(marca.valorMarca),
        texto(grupo.unidadMedida),
      ]);
    });
  });

  return generarPdfReporte({
    titulo: 'Podio',
    filtros: [etiquetaCompetencia(competencia)],
    columnas: ['Prueba', 'Puesto', 'Atleta', 'País', 'Marca', 'Unidad'],
    filas,
    nombreArchivo: NOMBRE_ARCHIVO_PODIO,
    fecha,
  });
};

export const generarPdfProgresion = ({
  progresion = null,
  fecha = new Date(),
} = {}) => {
  const datos = progresion ?? {};
  const filas = (datos.marcas ?? []).map((marca) => [
    formatearFecha(marca.fechaInicioComp),
    texto(marca.nombreComp),
    formatearFecha(marca.fechaRegMarca),
    formatearValor(marca.valorMarca),
    formatearPuesto(marca.puesto),
    formatearVariacion(marca.variacion),
    texto(marca.tendencia),
  ]);

  return generarPdfReporte({
    titulo: 'Progresión',
    filtros: [etiquetaAtleta(datos), etiquetaPrueba(datos)],
    columnas: [
      'Fecha de competencia',
      'Competencia',
      'Fecha de registro',
      'Marca',
      'Puesto',
      'Variación',
      'Tendencia',
    ],
    filas,
    nombreArchivo: NOMBRE_ARCHIVO_PROGRESION,
    fecha,
  });
};
