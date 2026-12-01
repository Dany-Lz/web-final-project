import { describe, expect, it } from 'vitest';
import {
  normalizarAtleta,
  validarCampo,
  validarFormulario,
} from './validacionesAtleta';

const HOY = new Date(2026, 5, 15);

const datosValidos = () => ({
  numId: '98010112345',
  nombre: 'Ana',
  apellidos: 'Pérez',
  fechaNacimiento: '1998-01-01',
  sexo: 'F',
  contacto: '555-1234',
  categoria: 'Amateur',
  idPais: 'CU',
});

describe('validarCampo numId', () => {
  it('exige el ID', () => {
    expect(validarCampo('numId', '', { hoy: HOY })).toBe('El ID es obligatorio.');
    expect(validarCampo('numId', null, { hoy: HOY })).toBe('El ID es obligatorio.');
  });

  it('exige exactamente 11 caracteres', () => {
    expect(validarCampo('numId', '1234567890', { hoy: HOY })).toBe(
      'El ID debe tener exactamente 11 dígitos.',
    );
    expect(validarCampo('numId', '123456789012', { hoy: HOY })).toBe(
      'El ID debe tener exactamente 11 dígitos.',
    );
  });

  it('rechaza caracteres no numéricos o espacios', () => {
    expect(validarCampo('numId', '1234567890a', { hoy: HOY })).toBe(
      'El ID solo puede contener números.',
    );
    expect(validarCampo('numId', '12345 67890', { hoy: HOY })).toBe(
      'El ID solo puede contener números.',
    );
  });

  it('rechaza fechas de calendario inválidas', () => {
    expect(validarCampo('numId', '99999976554', { hoy: HOY })).toBe(
      'El ID no contiene una fecha válida.',
    );
    expect(validarCampo('numId', '01022912345', { hoy: HOY })).toBe(
      'El ID no contiene una fecha válida.',
    );
  });

  it('acepta el 29 de febrero en años bisiestos', () => {
    expect(validarCampo('numId', '00022912345', { hoy: HOY })).toBe('');
    expect(validarCampo('numId', '24022912345', { hoy: HOY })).toBe('');
  });

  it('aplica la convención de siglo y rechaza fechas futuras', () => {
    expect(validarCampo('numId', '26061512345', { hoy: HOY })).toBe('');
    expect(validarCampo('numId', '26123112345', { hoy: HOY })).toBe(
      'La fecha del ID no puede ser futura.',
    );
    expect(validarCampo('numId', '27010112345', { hoy: HOY })).toBe('');
    expect(validarCampo('numId', '99010112345', { hoy: HOY })).toBe('');
  });
});

describe('validarCampo nombre y apellidos', () => {
  it('exige nombre no vacío y longitud 2-50 tras trim', () => {
    expect(validarCampo('nombre', '', { hoy: HOY })).toBe('El nombre es obligatorio.');
    expect(validarCampo('nombre', '   ', { hoy: HOY })).toBe('El nombre es obligatorio.');
    expect(validarCampo('nombre', 'A', { hoy: HOY })).toBe(
      'El nombre debe tener al menos 2 letras.',
    );
    expect(validarCampo('nombre', 'Al', { hoy: HOY })).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(50), { hoy: HOY })).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(51), { hoy: HOY })).toBe(
      'El nombre no puede superar los 50 caracteres.',
    );
    expect(validarCampo('nombre', '  Ana  ', { hoy: HOY })).toBe('');
  });

  it('acepta letras acentuadas, ñ, ü y espacios', () => {
    expect(validarCampo('nombre', 'José Ñúñez Ü', { hoy: HOY })).toBe('');
  });

  it('rechaza guiones, apóstrofos y números en el nombre', () => {
    expect(validarCampo('nombre', 'Ana-María', { hoy: HOY })).toBe(
      'El nombre solo puede contener letras y espacios.',
    );
    expect(validarCampo('nombre', "O'Neil", { hoy: HOY })).toBe(
      'El nombre solo puede contener letras y espacios.',
    );
    expect(validarCampo('nombre', 'Ana2', { hoy: HOY })).toBe(
      'El nombre solo puede contener letras y espacios.',
    );
  });

  it('aplica las mismas reglas a los apellidos', () => {
    expect(validarCampo('apellidos', '', { hoy: HOY })).toBe(
      'Los apellidos son obligatorios.',
    );
    expect(validarCampo('apellidos', 'P', { hoy: HOY })).toBe(
      'Los apellidos deben tener al menos 2 letras.',
    );
    expect(validarCampo('apellidos', 'P'.repeat(51), { hoy: HOY })).toBe(
      'Los apellidos no pueden superar los 50 caracteres.',
    );
    expect(validarCampo('apellidos', 'Pérez-Gómez', { hoy: HOY })).toBe(
      'Los apellidos solo pueden contener letras y espacios.',
    );
    expect(validarCampo('apellidos', '  Pérez  ', { hoy: HOY })).toBe('');
  });
});

describe('validarCampo fechaNacimiento', () => {
  it('exige fecha, valida formato y rechaza futuro', () => {
    expect(validarCampo('fechaNacimiento', '', { hoy: HOY })).toBe(
      'La fecha de nacimiento es obligatoria.',
    );
    expect(validarCampo('fechaNacimiento', '2023-02-29', { hoy: HOY })).toBe(
      'La fecha de nacimiento no es válida.',
    );
    expect(validarCampo('fechaNacimiento', '2026-06-16', { hoy: HOY })).toBe(
      'La fecha de nacimiento no puede ser futura.',
    );
  });

  it('exige edad entre 15 y 100 años inclusive', () => {
    expect(validarCampo('fechaNacimiento', '2011-06-16', { hoy: HOY })).toBe(
      'El atleta debe tener al menos 15 años.',
    );
    expect(validarCampo('fechaNacimiento', '2011-06-15', { hoy: HOY })).toBe('');
    expect(validarCampo('fechaNacimiento', '1926-06-15', { hoy: HOY })).toBe('');
    expect(validarCampo('fechaNacimiento', '1925-06-15', { hoy: HOY })).toBe(
      'Verifique la fecha, la edad no puede superar los 100 años.',
    );
  });
});

describe('validarCampo sexo', () => {
  it('exige M o F tras trim y mayúscula', () => {
    expect(validarCampo('sexo', '', { hoy: HOY })).toBe('El sexo es obligatorio.');
    expect(validarCampo('sexo', '   ', { hoy: HOY })).toBe('El sexo es obligatorio.');
    expect(validarCampo('sexo', 'm', { hoy: HOY })).toBe('');
    expect(validarCampo('sexo', ' f ', { hoy: HOY })).toBe('');
    expect(validarCampo('sexo', 'X', { hoy: HOY })).toBe('El sexo debe ser M o F.');
  });
});

describe('validarCampo contacto', () => {
  it('exige contacto y longitud 5-20 tras trim', () => {
    expect(validarCampo('contacto', '', { hoy: HOY })).toBe(
      'El contacto es obligatorio.',
    );
    expect(validarCampo('contacto', '1234', { hoy: HOY })).toBe(
      'El contacto debe tener entre 5 y 20 caracteres.',
    );
    expect(validarCampo('contacto', '12345', { hoy: HOY })).toBe('');
    expect(validarCampo('contacto', '1'.repeat(20), { hoy: HOY })).toBe('');
    expect(validarCampo('contacto', '1'.repeat(21), { hoy: HOY })).toBe(
      'El contacto debe tener entre 5 y 20 caracteres.',
    );
    expect(validarCampo('contacto', '  12345  ', { hoy: HOY })).toBe('');
  });

  it('rechaza caracteres inválidos y exige al menos un dígito', () => {
    expect(validarCampo('contacto', 'abcde', { hoy: HOY })).toBe(
      'El contacto solo puede contener números, guiones, paréntesis, espacios o +.',
    );
    expect(validarCampo('contacto', '-----', { hoy: HOY })).toBe(
      'El contacto debe incluir al menos un número.',
    );
    expect(validarCampo('contacto', '+1 (555) 123-4567', { hoy: HOY })).toBe('');
  });
});

describe('validarCampo categoria y pais', () => {
  it('exige categoría y restringe a los valores permitidos', () => {
    expect(validarCampo('categoria', '', { hoy: HOY })).toBe(
      'La categoría es obligatoria.',
    );
    expect(validarCampo('categoria', '   ', { hoy: HOY })).toBe(
      'La categoría es obligatoria.',
    );
    expect(validarCampo('categoria', 'Amateur', { hoy: HOY })).toBe('');
    expect(validarCampo('categoria', 'amateur', { hoy: HOY })).toBe(
      'La categoría debe ser Principiante, Amateur o Profesional.',
    );
    expect(validarCampo('categoria', 'Senior', { hoy: HOY })).toBe(
      'La categoría debe ser Principiante, Amateur o Profesional.',
    );
  });

  it('exige país', () => {
    expect(validarCampo('idPais', '', { hoy: HOY })).toBe(
      'Debe seleccionar un país.',
    );
    expect(validarCampo('idPais', null, { hoy: HOY })).toBe(
      'Debe seleccionar un país.',
    );
    expect(validarCampo('idPais', 'CU', { hoy: HOY })).toBe('');
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario(datosValidos(), { hoy: HOY });
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerError).toBe('');
  });

  it('reporta el primer campo inválido en el orden determinista', () => {
    const datos = {
      ...datosValidos(),
      numId: '',
      nombre: '',
      apellidos: '',
      fechaNacimiento: '',
      sexo: '',
      contacto: '',
      categoria: '',
      idPais: '',
    };
    const resultado = validarFormulario(datos, { hoy: HOY });
    expect(resultado.valido).toBe(false);
    expect(resultado.primerError).toBe('El ID es obligatorio.');
    expect(Object.keys(resultado.errores)[0]).toBe('numId');
  });

  it('con ID válido reporta primero el nombre', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), nombre: '', apellidos: '' },
      { hoy: HOY },
    );
    expect(resultado.primerError).toBe('El nombre es obligatorio.');
    expect(resultado.errores.nombre).toBe('El nombre es obligatorio.');
    expect(resultado.errores.apellidos).toBe('Los apellidos son obligatorios.');
  });

  it('en edición ignora el formato y la obligatoriedad del ID', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), numId: '123' },
      { hoy: HOY, esEdicion: true },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores.numId).toBeUndefined();
  });

  it('en edición reporta primero el nombre', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), numId: '123', nombre: '' },
      { hoy: HOY, esEdicion: true },
    );
    expect(resultado.primerError).toBe('El nombre es obligatorio.');
  });
});

describe('normalizarAtleta', () => {
  it('aplica trim a nombre, apellidos, contacto, categoría y sexo', () => {
    const normalizado = normalizarAtleta({
      numId: ' 98010112345 ',
      nombre: '  Ana  ',
      apellidos: '  Pérez  ',
      fechaNacimiento: ' 1998-01-01 ',
      sexo: ' f ',
      contacto: '  555-1234  ',
      categoria: '  Amateur  ',
      idPais: '  CU  ',
    });

    expect(normalizado).toEqual({
      numId: ' 98010112345 ',
      nombre: 'Ana',
      apellidos: 'Pérez',
      fechaNacimiento: ' 1998-01-01 ',
      sexo: 'F',
      contacto: '555-1234',
      categoria: 'Amateur',
      idPais: '  CU  ',
    });
  });

  it('convierte nulos en cadenas vacías al normalizar', () => {
    const normalizado = normalizarAtleta({
      numId: null,
      nombre: null,
      apellidos: null,
      fechaNacimiento: null,
      sexo: null,
      contacto: null,
      categoria: null,
      idPais: null,
    });

    expect(normalizado.nombre).toBe('');
    expect(normalizado.sexo).toBe('');
    expect(normalizado.categoria).toBe('');
  });
});
