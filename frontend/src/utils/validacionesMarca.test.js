import { describe, expect, it } from 'vitest';
import {
  MENSAJE_FECHA_ANTERIOR,
  MENSAJE_FECHA_POSTERIOR,
  MENSAJE_PUESTO_INVALIDO,
  MENSAJE_PUESTO_OBLIGATORIO,
  MENSAJE_VALOR_INVALIDO,
  MENSAJE_VALOR_OBLIGATORIO,
  normalizarMarca,
  validarCampo,
  validarFechaRegistro,
  validarFormulario,
  validarPuesto,
  validarValorMarca,
} from './validacionesMarca';

const COMPETENCIA = {
  fechaInicio: '2026-10-05',
  fechaFin: '2026-10-10',
};

describe('validarValorMarca', () => {
  it('exige el valor cuando falta o está vacío', () => {
    expect(validarValorMarca(null)).toBe(MENSAJE_VALOR_OBLIGATORIO);
    expect(validarValorMarca(undefined)).toBe(MENSAJE_VALOR_OBLIGATORIO);
    expect(validarValorMarca('')).toBe(MENSAJE_VALOR_OBLIGATORIO);
    expect(validarValorMarca('   ')).toBe(MENSAJE_VALOR_OBLIGATORIO);
  });

  it('acepta coma o punto con hasta 2 decimales', () => {
    expect(validarValorMarca('9,92')).toBe('');
    expect(validarValorMarca('9.92')).toBe('');
    expect(validarValorMarca('9')).toBe('');
    expect(validarValorMarca('9,90')).toBe('');
    expect(validarValorMarca('9.900')).toBe('');
    expect(validarValorMarca(9.92)).toBe('');
  });

  it('rechaza cero, negativos, texto y más de 2 decimales', () => {
    expect(validarValorMarca(0)).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('0')).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('-1')).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('abc')).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('9,925')).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('1,005')).toBe(MENSAJE_VALOR_INVALIDO);
    expect(validarValorMarca('99999999.991')).toBe(MENSAJE_VALOR_INVALIDO);
  });

  it('acepta el máximo y rechaza valores mayores', () => {
    expect(validarValorMarca('99999999.99')).toBe('');
    expect(validarValorMarca('100000000')).toBe(MENSAJE_VALOR_INVALIDO);
  });
});

describe('validarPuesto', () => {
  it('exige el puesto cuando falta o está vacío', () => {
    expect(validarPuesto(null)).toBe(MENSAJE_PUESTO_OBLIGATORIO);
    expect(validarPuesto(undefined)).toBe(MENSAJE_PUESTO_OBLIGATORIO);
    expect(validarPuesto('')).toBe(MENSAJE_PUESTO_OBLIGATORIO);
    expect(validarPuesto('   ')).toBe(MENSAJE_PUESTO_OBLIGATORIO);
  });

  it('acepta enteros entre 1 y 999', () => {
    expect(validarPuesto(1)).toBe('');
    expect(validarPuesto('1')).toBe('');
    expect(validarPuesto('3')).toBe('');
    expect(validarPuesto(999)).toBe('');
    expect(validarPuesto('999')).toBe('');
  });

  it('rechaza cero, negativos, decimales, texto y mayores que 999', () => {
    expect(validarPuesto(0)).toBe(MENSAJE_PUESTO_INVALIDO);
    expect(validarPuesto('-1')).toBe(MENSAJE_PUESTO_INVALIDO);
    expect(validarPuesto('1.5')).toBe(MENSAJE_PUESTO_INVALIDO);
    expect(validarPuesto('abc')).toBe(MENSAJE_PUESTO_INVALIDO);
    expect(validarPuesto(1000)).toBe(MENSAJE_PUESTO_INVALIDO);
    expect(validarPuesto('100099')).toBe(MENSAJE_PUESTO_INVALIDO);
  });
});

describe('validarFechaRegistro', () => {
  it('acepta la fecha vacía u omitida', () => {
    expect(validarFechaRegistro('')).toBe('');
    expect(validarFechaRegistro(null)).toBe('');
    expect(validarFechaRegistro('   ', { competencia: COMPETENCIA })).toBe('');
  });

  it('acepta los límites inclusive dentro del rango', () => {
    expect(
      validarFechaRegistro('2026-10-05', { competencia: COMPETENCIA }),
    ).toBe('');
    expect(
      validarFechaRegistro('2026-10-10', { competencia: COMPETENCIA }),
    ).toBe('');
  });

  it('rechaza fechas fuera del rango de la competencia', () => {
    expect(
      validarFechaRegistro('2026-10-04', { competencia: COMPETENCIA }),
    ).toBe(MENSAJE_FECHA_ANTERIOR);
    expect(
      validarFechaRegistro('2026-10-11', { competencia: COMPETENCIA }),
    ).toBe(MENSAJE_FECHA_POSTERIOR);
  });

  it('acepta cualquier fecha cuando la competencia no tiene fechas', () => {
    expect(
      validarFechaRegistro('2030-01-01', { competencia: {} }),
    ).toBe('');
    expect(validarFechaRegistro('2030-01-01')).toBe('');
  });

  it('conserva la fecha heredada si no se modifica', () => {
    expect(
      validarFechaRegistro('2025-01-01', {
        competencia: COMPETENCIA,
        fechaHeredada: '2025-01-01',
      }),
    ).toBe('');
  });

  it('valida una fecha heredada modificada fuera de rango', () => {
    expect(
      validarFechaRegistro('2025-01-01', {
        competencia: COMPETENCIA,
        fechaHeredada: '2024-01-01',
      }),
    ).toBe(MENSAJE_FECHA_ANTERIOR);
  });

  it('acepta los alias de fechas de competencia', () => {
    expect(
      validarFechaRegistro('2026-10-04', {
        fechaInicioComp: '2026-10-05',
        fechaFinComp: '2026-10-10',
      }),
    ).toBe(MENSAJE_FECHA_ANTERIOR);
  });
});

describe('validarCampo y validarFormulario', () => {
  it('delega cada campo a su regla', () => {
    expect(validarCampo('valorMarca', '')).toBe(MENSAJE_VALOR_OBLIGATORIO);
    expect(validarCampo('puesto', '')).toBe(MENSAJE_PUESTO_OBLIGATORIO);
    expect(
      validarCampo('fechaRegMarca', '2026-10-04', {
        competencia: COMPETENCIA,
      }),
    ).toBe(MENSAJE_FECHA_ANTERIOR);
    expect(validarCampo('desconocido', 'x')).toBe('');
  });

  it('acepta un formulario válido', () => {
    const resultado = validarFormulario(
      { valorMarca: '9,92', puesto: '1', fechaRegMarca: '2026-10-05' },
      { competencia: COMPETENCIA },
    );

    expect(resultado).toEqual({
      valido: true,
      errores: {},
      primerCampo: '',
      primerError: '',
    });
  });

  it('reporta todos los errores y el primero en orden de servidor', () => {
    const resultado = validarFormulario(
      { valorMarca: '', puesto: '', fechaRegMarca: '2026-10-04' },
      { competencia: COMPETENCIA },
    );

    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('valorMarca');
    expect(resultado.primerError).toBe(MENSAJE_VALOR_OBLIGATORIO);
    expect(resultado.errores).toEqual({
      valorMarca: MENSAJE_VALOR_OBLIGATORIO,
      puesto: MENSAJE_PUESTO_OBLIGATORIO,
      fechaRegMarca: MENSAJE_FECHA_ANTERIOR,
    });
  });

  it('trata datos nulos como formulario vacío', () => {
    const resultado = validarFormulario(null);

    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('valorMarca');
    expect(resultado.errores.puesto).toBe(MENSAJE_PUESTO_OBLIGATORIO);
    expect(resultado.errores.fechaRegMarca).toBeUndefined();
  });

  it('aplica la fecha heredada sin cambios', () => {
    const resultado = validarFormulario(
      { valorMarca: '9,92', puesto: 1, fechaRegMarca: '2025-01-01' },
      { competencia: COMPETENCIA, fechaHeredada: '2025-01-01' },
    );

    expect(resultado.valido).toBe(true);
  });
});

describe('normalizarMarca', () => {
  it('recorta textos, convierte coma decimal y descarta campos extra', () => {
    expect(
      normalizarMarca({
        idMarca: ' M002 ',
        idAtleta: ' 95051200123 ',
        idComp: ' C004 ',
        idTipoPrueba: '1',
        valorMarca: '9,92',
        puesto: '2',
        fechaRegMarca: ' 2024-06-04 ',
        nombreAtleta: 'Juan',
      }),
    ).toEqual({
      idMarca: 'M002',
      idAtleta: '95051200123',
      idComp: 'C004',
      idTipoPrueba: 1,
      valorMarca: 9.92,
      puesto: 2,
      fechaRegMarca: '2024-06-04',
    });
  });

  it('deja nulos los campos vacíos y acepta números', () => {
    expect(
      normalizarMarca({
        idMarca: '',
        idAtleta: '',
        idComp: '',
        idTipoPrueba: '',
        valorMarca: '',
        puesto: '',
        fechaRegMarca: '',
      }),
    ).toEqual({
      idMarca: null,
      idAtleta: '',
      idComp: '',
      idTipoPrueba: null,
      valorMarca: null,
      puesto: null,
      fechaRegMarca: null,
    });

    expect(
      normalizarMarca({
        idTipoPrueba: 3,
        valorMarca: 10.5,
        puesto: 1,
        fechaRegMarca: '2024-06-04',
      }),
    ).toEqual({
      idMarca: null,
      idAtleta: '',
      idComp: '',
      idTipoPrueba: 3,
      valorMarca: 10.5,
      puesto: 1,
      fechaRegMarca: '2024-06-04',
    });
  });
});
