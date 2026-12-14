import { describe, expect, it } from 'vitest';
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

describe('formatoReportes', () => {
  it('formatea las fechas ISO como dd/mm/aaaa', () => {
    expect(formatearFecha('2024-06-04')).toBe('04/06/2024');
    expect(formatearFecha('2026-12-12')).toBe('12/12/2026');
    expect(formatearFecha('2024-6-4')).toBe('04/06/2024');
    expect(formatearFecha('2024-06-04T10:30:00')).toBe('04/06/2024');
  });

  it('muestra las fechas ausentes o inválidas como valor ausente', () => {
    expect(formatearFecha(null)).toBe(VALOR_AUSENTE);
    expect(formatearFecha(undefined)).toBe(VALOR_AUSENTE);
    expect(formatearFecha('')).toBe(VALOR_AUSENTE);
    expect(formatearFecha('sin-fecha')).toBe(VALOR_AUSENTE);
    expect(formatearFecha('2024-13')).toBe(VALOR_AUSENTE);
    expect(formatearFecha(new Date('fecha inválida'))).toBe(VALOR_AUSENTE);
  });

  it('formatea una fecha local como dd/mm/aaaa hh:mm', () => {
    const fecha = new Date(2026, 11, 13, 9, 5);

    expect(formatearFechaHora(fecha)).toBe('13/12/2026 09:05');
  });

  it('formatea valores con coma decimal y dos decimales', () => {
    expect(formatearValor(9.92)).toBe('9,92');
    expect(formatearValor(10)).toBe('10,00');
    expect(formatearValor('7.5')).toBe('7,50');
    expect(formatearValor(null)).toBe(VALOR_AUSENTE);
    expect(formatearValor(undefined)).toBe(VALOR_AUSENTE);
    expect(formatearValor('abc')).toBe(VALOR_AUSENTE);
  });

  it('formatea medallas y puestos como enteros', () => {
    expect(formatearMedallas(4)).toBe('4');
    expect(formatearMedallas(0)).toBe('0');
    expect(formatearMedallas('3')).toBe('3');
    expect(formatearMedallas(null)).toBe(VALOR_AUSENTE);
    expect(formatearMedallas(undefined)).toBe(VALOR_AUSENTE);

    expect(formatearPuesto(1)).toBe('1');
    expect(formatearPuesto(null)).toBe(VALOR_AUSENTE);
  });

  it('formatea la variación con signo y dos decimales', () => {
    expect(formatearVariacion(0.43)).toBe('+0,43');
    expect(formatearVariacion(-0.1)).toBe('-0,10');
    expect(formatearVariacion(0)).toBe('0,00');
    expect(formatearVariacion(null)).toBe(VALOR_AUSENTE);
    expect(formatearVariacion(undefined)).toBe(VALOR_AUSENTE);
  });

  it('etiqueta la competencia con su nombre o "Todas las competencias"', () => {
    expect(etiquetaCompetencia(null)).toBe('Todas las competencias');
    expect(etiquetaCompetencia(undefined)).toBe('Todas las competencias');
    expect(etiquetaCompetencia('  ')).toBe('Todas las competencias');
    expect(etiquetaCompetencia('Juegos Nacionales')).toBe('Juegos Nacionales');
    expect(etiquetaCompetencia({ nombreComp: 'Copa Panamericana' })).toBe('Copa Panamericana');
    expect(etiquetaCompetencia({ nombre: 'Campeonato Nacional' })).toBe('Campeonato Nacional');
  });

  it('etiqueta al atleta con nombre y CI', () => {
    expect(etiquetaAtleta({
      nombreAtleta: 'Juan',
      apellidosAtleta: 'Pérez Rodríguez',
      ciAtleta: '95051200123',
    })).toBe('Atleta: Juan Pérez Rodríguez (95051200123)');
    expect(etiquetaAtleta({
      nombre: 'Ana',
      apellidos: 'Martínez Sánchez',
      numId: '97010100456',
    })).toBe('Atleta: Ana Martínez Sánchez (97010100456)');
    expect(etiquetaAtleta(null)).toBe('Atleta: —');
  });

  it('etiqueta la prueba con su nombre y unidad', () => {
    expect(etiquetaPrueba({ nombrePrueba: '100m planos', unidadMedida: 'segundos' }))
      .toBe('Prueba: 100m planos (segundos)');
    expect(etiquetaPrueba({ nombre: 'Salto largo', unidadMedida: 'metros' }))
      .toBe('Prueba: Salto largo (metros)');
    expect(etiquetaPrueba('Maratón')).toBe('Prueba: Maratón');
    expect(etiquetaPrueba(null)).toBe('Prueba: —');
  });
});
