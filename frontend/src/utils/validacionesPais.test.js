import { describe, expect, it } from 'vitest';
import {
  normalizarPais,
  validarCampo,
  validarFormulario,
} from './validacionesPais';

describe('validarCampo id', () => {
  it('exige el ID del país', () => {
    expect(validarCampo('id', '')).toBe('El ID del país es obligatorio.');
    expect(validarCampo('id', '   ')).toBe('El ID del país es obligatorio.');
    expect(validarCampo('id', null)).toBe('El ID del país es obligatorio.');
  });

  it('exige exactamente 3 letras', () => {
    expect(validarCampo('id', 'CU')).toBe(
      'El ID del país debe tener exactamente 3 letras (A-Z).',
    );
    expect(validarCampo('id', 'CUBA')).toBe(
      'El ID del país debe tener exactamente 3 letras (A-Z).',
    );
    expect(validarCampo('id', 'C1B')).toBe(
      'El ID del país debe tener exactamente 3 letras (A-Z).',
    );
  });

  it('acepta el ID con espacios y minúsculas (se normaliza al guardar)', () => {
    expect(validarCampo('id', ' cub ')).toBe('');
    expect(validarCampo('id', 'CUB')).toBe('');
  });
});

describe('validarCampo nombre', () => {
  it('exige el nombre del país', () => {
    expect(validarCampo('nombre', '')).toBe('El nombre del país es obligatorio.');
    expect(validarCampo('nombre', '   ')).toBe(
      'El nombre del país es obligatorio.',
    );
  });

  it('respeta la longitud de 2 a 100 caracteres tras trim', () => {
    expect(validarCampo('nombre', 'A')).toBe(
      'El nombre del país debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', 'Al')).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(100))).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(101))).toBe(
      'El nombre del país debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', '  Cuba  ')).toBe('');
  });

  it('acepta letras acentuadas, ñ, ü, espacios, guiones, apóstrofos y puntos', () => {
    expect(validarCampo('nombre', 'Côte d’Ivoire')).toBe('');
    expect(validarCampo('nombre', "Guinea-Bissau")).toBe('');
    expect(validarCampo('nombre', "Timor-Leste O'Brien")).toBe('');
    expect(validarCampo('nombre', 'República. Democrática')).toBe('');
    expect(validarCampo('nombre', 'España Ü')).toBe('');
  });

  it('rechaza caracteres no permitidos', () => {
    expect(validarCampo('nombre', 'Cuba123')).toBe(
      'El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'Cuba@')).toBe(
      'El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'Cuba/Estados')).toBe(
      'El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario({ id: 'CUB', nombre: 'Cuba' });
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerError).toBe('');
  });

  it('reporta el primer campo inválido en el orden ID y nombre', () => {
    const resultado = validarFormulario({ id: '', nombre: '' });
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('id');
    expect(resultado.primerError).toBe('El ID del país es obligatorio.');
    expect(resultado.errores.nombre).toBe('El nombre del país es obligatorio.');
  });

  it('con ID válido reporta primero el nombre', () => {
    const resultado = validarFormulario({ id: 'CUB', nombre: 'A' });
    expect(resultado.primerError).toBe(
      'El nombre del país debe tener entre 2 y 100 caracteres.',
    );
  });

  it('en edición ignora el ID y solo valida el nombre', () => {
    const resultado = validarFormulario(
      { id: '12', nombre: 'Cuba' },
      { esEdicion: true },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores.id).toBeUndefined();
  });

  it('en edición reporta primero el nombre', () => {
    const resultado = validarFormulario(
      { id: '12', nombre: '' },
      { esEdicion: true },
    );
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe('El nombre del país es obligatorio.');
  });
});

describe('normalizarPais', () => {
  it('aplica trim al nombre y trim más mayúsculas al ID', () => {
    expect(normalizarPais({ id: ' cub ', nombre: '  Cuba  ' })).toEqual({
      id: 'CUB',
      nombre: 'Cuba',
    });
  });

  it('convierte nulos en cadenas vacías', () => {
    expect(normalizarPais({ id: null, nombre: null })).toEqual({
      id: '',
      nombre: '',
    });
  });
});
