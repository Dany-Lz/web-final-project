import { describe, expect, it } from 'vitest';
import {
  normalizarCompetencia,
  validarCampo,
  validarFormulario,
} from './validacionesCompetencia';

const datosValidos = () => ({
  nombre: 'Maratón de Bogotá',
  fechaInicio: '2026-08-15',
  fechaFin: '2026-08-15',
  idSede: 'EST',
});

const MENSAJE_NOMBRE =
  'El nombre de la competencia debe tener entre 1 y 100 caracteres.';

describe('validarCampo nombre', () => {
  it('exige el nombre y su longitud de 1 a 100 caracteres', () => {
    expect(validarCampo('nombre', '')).toBe(MENSAJE_NOMBRE);
    expect(validarCampo('nombre', '   ')).toBe(MENSAJE_NOMBRE);
    expect(validarCampo('nombre', null)).toBe(MENSAJE_NOMBRE);
    expect(validarCampo('nombre', 'A')).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(100))).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(101))).toBe(MENSAJE_NOMBRE);
  });

  it('aplica trim y acepta cualquier carácter dentro de la longitud', () => {
    expect(validarCampo('nombre', '  Maratón de Bogotá  ')).toBe('');
    expect(validarCampo('nombre', 'Carrera 10K #1')).toBe('');
    expect(validarCampo('nombre', '  ' + 'A'.repeat(100) + '  ')).toBe('');
  });
});

describe('validarCampo fechas', () => {
  it('exige la fecha de inicio', () => {
    expect(validarCampo('fechaInicio', '')).toBe(
      'La fecha de inicio es obligatoria.',
    );
    expect(validarCampo('fechaInicio', '   ')).toBe(
      'La fecha de inicio es obligatoria.',
    );
    expect(validarCampo('fechaInicio', null)).toBe(
      'La fecha de inicio es obligatoria.',
    );
    expect(validarCampo('fechaInicio', '2026-08-15')).toBe('');
  });

  it('exige la fecha de fin previsto', () => {
    expect(validarCampo('fechaFin', '')).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(validarCampo('fechaFin', '   ')).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(validarCampo('fechaFin', null)).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(validarCampo('fechaFin', '2026-08-15')).toBe('');
  });

  it('rechaza una fecha de fin anterior a la de inicio', () => {
    expect(
      validarCampo('fechaFin', '2026-08-14', { fechaInicio: '2026-08-15' }),
    ).toBe(
      'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
    );
  });

  it('acepta fechas iguales y fechas del pasado', () => {
    expect(
      validarCampo('fechaFin', '2026-08-15', { fechaInicio: '2026-08-15' }),
    ).toBe('');
    expect(
      validarCampo('fechaFin', '2024-01-01', { fechaInicio: '2024-01-01' }),
    ).toBe('');
    expect(
      validarCampo('fechaInicio', '2024-01-01', { fechaFin: '2024-01-01' }),
    ).toBe('');
  });
});

describe('validarCampo sede', () => {
  it('exige la sede', () => {
    expect(validarCampo('idSede', '')).toBe('La sede es obligatoria.');
    expect(validarCampo('idSede', '   ')).toBe('La sede es obligatoria.');
    expect(validarCampo('idSede', null)).toBe('La sede es obligatoria.');
    expect(validarCampo('sede', '   ')).toBe('La sede es obligatoria.');
  });

  it('acepta una sede informada', () => {
    expect(validarCampo('idSede', 'EST')).toBe('');
    expect(validarCampo('idSede', ' est ')).toBe('');
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario(datosValidos());
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerCampo).toBe('');
    expect(resultado.primerError).toBe('');
  });

  it('reporta el primer campo inválido en el orden nombre, inicio, fin y sede', () => {
    const resultado = validarFormulario({
      nombre: '',
      fechaInicio: '',
      fechaFin: '',
      idSede: '',
    });
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(MENSAJE_NOMBRE);
    expect(resultado.errores.fechaInicio).toBe(
      'La fecha de inicio es obligatoria.',
    );
    expect(resultado.errores.fechaFin).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(resultado.errores.idSede).toBe('La sede es obligatoria.');
  });

  it('con nombre válido reporta primero la fecha de inicio', () => {
    const resultado = validarFormulario({
      nombre: 'Maratón',
      fechaInicio: '',
      fechaFin: '',
      idSede: 'EST',
    });
    expect(resultado.primerCampo).toBe('fechaInicio');
    expect(resultado.primerError).toBe('La fecha de inicio es obligatoria.');
    expect(resultado.errores.fechaFin).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(resultado.errores.idSede).toBeUndefined();
  });

  it('con fechas válidas reporta primero el orden invertido', () => {
    const resultado = validarFormulario({
      nombre: 'Maratón',
      fechaInicio: '2026-08-15',
      fechaFin: '2026-08-14',
      idSede: 'EST',
    });
    expect(resultado.primerCampo).toBe('fechaFin');
    expect(resultado.primerError).toBe(
      'La fecha de fin previsto no puede ser anterior a la fecha de inicio.',
    );
  });

  it('con nombre y fechas válidas reporta primero la sede', () => {
    const resultado = validarFormulario({
      ...datosValidos(),
      idSede: '',
    });
    expect(resultado.primerCampo).toBe('idSede');
    expect(resultado.primerError).toBe('La sede es obligatoria.');
  });

  it('en edición de una competencia Programada valida todos los campos', () => {
    const resultado = validarFormulario(
      { nombre: '', fechaInicio: '', fechaFin: '', idSede: '' },
      { esEdicion: true, estado: 'Programada' },
    );
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.errores.fechaInicio).toBe(
      'La fecha de inicio es obligatoria.',
    );
    expect(resultado.errores.fechaFin).toBe(
      'La fecha de fin previsto es obligatoria.',
    );
    expect(resultado.errores.idSede).toBe('La sede es obligatoria.');
  });

  it('en edición fuera de Programada valida solo el nombre', () => {
    const resultado = validarFormulario(
      {
        nombre: 'Maratón actualizado',
        fechaInicio: '',
        fechaFin: '',
        idSede: '',
      },
      { esEdicion: true, estado: 'En curso' },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
  });

  it('en edición fuera de Programada exige el nombre', () => {
    const resultado = validarFormulario(
      { nombre: '   ', fechaInicio: '', fechaFin: '', idSede: '' },
      { esEdicion: true, estado: 'Finalizada' },
    );
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(MENSAJE_NOMBRE);
    expect(resultado.errores.fechaInicio).toBeUndefined();
    expect(resultado.errores.fechaFin).toBeUndefined();
    expect(resultado.errores.idSede).toBeUndefined();
  });
});

describe('normalizarCompetencia', () => {
  it('aplica trim al nombre, las fechas y la sede, y mayúsculas a la sede', () => {
    expect(
      normalizarCompetencia({
        nombre: '  Maratón de Bogotá  ',
        fechaInicio: ' 2026-08-15 ',
        fechaFin: ' 2026-08-16 ',
        idSede: ' est ',
      }),
    ).toEqual({
      nombre: 'Maratón de Bogotá',
      fechaInicio: '2026-08-15',
      fechaFin: '2026-08-16',
      idSede: 'EST',
    });
  });

  it('convierte nulos y ausentes en cadenas vacías', () => {
    expect(
      normalizarCompetencia({
        nombre: null,
        fechaInicio: null,
        fechaFin: undefined,
        idSede: null,
      }),
    ).toEqual({
      nombre: '',
      fechaInicio: '',
      fechaFin: '',
      idSede: '',
    });
  });
});
