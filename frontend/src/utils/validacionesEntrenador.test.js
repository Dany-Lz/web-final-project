import { describe, expect, it } from 'vitest';
import {
  normalizarEntrenador,
  validarCampo,
  validarFormulario,
} from './validacionesEntrenador';

const HOY = new Date(2026, 5, 15);

const datosValidos = () => ({
  ci: '75031000001',
  nombre: 'Ana',
  apellidos: 'Pérez',
  direccion: 'Calle 1',
});

describe('validarCampo ci', () => {
  it('exige el CI', () => {
    expect(validarCampo('ci', '', { hoy: HOY })).toBe(
      'El CI del entrenador es obligatorio.',
    );
    expect(validarCampo('ci', null, { hoy: HOY })).toBe(
      'El CI del entrenador es obligatorio.',
    );
    expect(validarCampo('ci', '   ', { hoy: HOY })).toBe(
      'El CI del entrenador es obligatorio.',
    );
  });

  it('exige exactamente 11 dígitos', () => {
    expect(validarCampo('ci', '1234567890', { hoy: HOY })).toBe(
      'El CI del entrenador debe tener 11 dígitos.',
    );
    expect(validarCampo('ci', '123456789012', { hoy: HOY })).toBe(
      'El CI del entrenador debe tener 11 dígitos.',
    );
    expect(validarCampo('ci', '1234567890a', { hoy: HOY })).toBe(
      'El CI del entrenador debe tener 11 dígitos.',
    );
    expect(validarCampo('ci', '12345 67890', { hoy: HOY })).toBe(
      'El CI del entrenador debe tener 11 dígitos.',
    );
  });

  it('rechaza fechas de calendario inválidas', () => {
    expect(validarCampo('ci', '00023012345', { hoy: HOY })).toBe(
      'El CI del entrenador no contiene una fecha válida.',
    );
    expect(validarCampo('ci', '01133112345', { hoy: HOY })).toBe(
      'El CI del entrenador no contiene una fecha válida.',
    );
  });

  it('acepta el 29 de febrero en años bisiestos', () => {
    expect(validarCampo('ci', '00022912345', { hoy: HOY })).toBe('');
    expect(validarCampo('ci', '01022912345', { hoy: HOY })).toBe(
      'El CI del entrenador no contiene una fecha válida.',
    );
  });

  it('aplica la convención de siglo y rechaza fechas futuras', () => {
    expect(validarCampo('ci', '26061512345', { hoy: HOY })).toBe('');
    expect(validarCampo('ci', '26061612345', { hoy: HOY })).toBe(
      'El CI del entrenador no puede corresponder a una fecha futura.',
    );
    expect(validarCampo('ci', '26123112345', { hoy: HOY })).toBe(
      'El CI del entrenador no puede corresponder a una fecha futura.',
    );
    expect(validarCampo('ci', '27010112345', { hoy: HOY })).toBe('');
    expect(validarCampo('ci', '99010112345', { hoy: HOY })).toBe('');
  });

  it('ignora el CI en edición', () => {
    expect(
      validarCampo('ci', '123', { hoy: HOY, esEdicion: true }),
    ).toBe('');
  });
});

describe('validarCampo nombre y apellidos', () => {
  it('exige nombre y longitud 2-50 tras colapsar espacios', () => {
    expect(validarCampo('nombre', '', { hoy: HOY })).toBe(
      'El nombre del entrenador es obligatorio.',
    );
    expect(validarCampo('nombre', '   ', { hoy: HOY })).toBe(
      'El nombre del entrenador es obligatorio.',
    );
    expect(validarCampo('nombre', 'A', { hoy: HOY })).toBe(
      'El nombre del entrenador debe tener entre 2 y 50 caracteres.',
    );
    expect(validarCampo('nombre', 'Al', { hoy: HOY })).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(50), { hoy: HOY })).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(51), { hoy: HOY })).toBe(
      'El nombre del entrenador debe tener entre 2 y 50 caracteres.',
    );
    expect(validarCampo('nombre', '  Ana   María  ', { hoy: HOY })).toBe('');
  });

  it('acepta letras acentuadas, ñ, ü y espacios', () => {
    expect(validarCampo('nombre', 'José Ñúñez Ü', { hoy: HOY })).toBe('');
  });

  it('rechaza guiones, apóstrofos y números en el nombre', () => {
    expect(validarCampo('nombre', 'Ana-María', { hoy: HOY })).toBe(
      'El nombre del entrenador solo puede contener letras y espacios.',
    );
    expect(validarCampo('nombre', "O'Neil", { hoy: HOY })).toBe(
      'El nombre del entrenador solo puede contener letras y espacios.',
    );
    expect(validarCampo('nombre', 'Ana2', { hoy: HOY })).toBe(
      'El nombre del entrenador solo puede contener letras y espacios.',
    );
  });

  it('aplica las mismas reglas a los apellidos', () => {
    expect(validarCampo('apellidos', '', { hoy: HOY })).toBe(
      'Los apellidos del entrenador son obligatorios.',
    );
    expect(validarCampo('apellidos', 'P', { hoy: HOY })).toBe(
      'Los apellidos del entrenador deben tener entre 2 y 50 caracteres.',
    );
    expect(validarCampo('apellidos', 'P'.repeat(51), { hoy: HOY })).toBe(
      'Los apellidos del entrenador deben tener entre 2 y 50 caracteres.',
    );
    expect(validarCampo('apellidos', 'Pérez-Gómez', { hoy: HOY })).toBe(
      'Los apellidos del entrenador solo pueden contener letras y espacios.',
    );
    expect(validarCampo('apellidos', '  Pérez   Gómez  ', { hoy: HOY })).toBe(
      '',
    );
  });
});

describe('validarCampo dirección', () => {
  it('permite una dirección vacía o nula', () => {
    expect(validarCampo('direccion', '', { hoy: HOY })).toBe('');
    expect(validarCampo('direccion', null, { hoy: HOY })).toBe('');
    expect(validarCampo('direccion', '   ', { hoy: HOY })).toBe('');
  });

  it('limita la dirección a 200 caracteres tras trim', () => {
    expect(validarCampo('direccion', 'A'.repeat(200), { hoy: HOY })).toBe('');
    expect(validarCampo('direccion', `  ${'A'.repeat(200)}  `, { hoy: HOY })).toBe(
      '',
    );
    expect(validarCampo('direccion', 'A'.repeat(201), { hoy: HOY })).toBe(
      'La dirección no puede superar los 200 caracteres.',
    );
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario(datosValidos(), { hoy: HOY });
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerError).toBe('');
    expect(resultado.primerCampo).toBe('');
  });

  it('reporta el primer campo inválido en el orden determinista', () => {
    const resultado = validarFormulario(
      { ci: '', nombre: '', apellidos: '', direccion: 'A'.repeat(201) },
      { hoy: HOY },
    );
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('ci');
    expect(resultado.primerError).toBe('El CI del entrenador es obligatorio.');
    expect(Object.keys(resultado.errores)[0]).toBe('ci');
    expect(resultado.errores.direccion).toBe(
      'La dirección no puede superar los 200 caracteres.',
    );
  });

  it('con CI válido reporta primero el nombre', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), nombre: '', apellidos: '' },
      { hoy: HOY },
    );
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre del entrenador es obligatorio.',
    );
    expect(resultado.errores.apellidos).toBe(
      'Los apellidos del entrenador son obligatorios.',
    );
  });

  it('en edición ignora el CI y reporta primero el nombre', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), ci: '123', nombre: '' },
      { hoy: HOY, esEdicion: true },
    );
    expect(resultado.errores.ci).toBeUndefined();
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre del entrenador es obligatorio.',
    );
  });

  it('en edición acepta datos válidos sin validar el CI', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), ci: '123' },
      { hoy: HOY, esEdicion: true },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores.ci).toBeUndefined();
  });
});

describe('normalizarEntrenador', () => {
  it('aplica trim al CI y a la dirección, y colapsa nombre y apellidos', () => {
    const normalizado = normalizarEntrenador({
      ci: ' 75031000001 ',
      nombre: '  Ana   María ',
      apellidos: '  Pérez   Gómez  ',
      direccion: '  Calle 1  ',
    });

    expect(normalizado).toEqual({
      ci: '75031000001',
      nombre: 'Ana María',
      apellidos: 'Pérez Gómez',
      direccion: 'Calle 1',
    });
  });

  it('convierte nulos y ausentes en cadenas vacías', () => {
    const normalizado = normalizarEntrenador({
      ci: null,
      nombre: null,
      apellidos: undefined,
      direccion: null,
    });

    expect(normalizado).toEqual({
      ci: '',
      nombre: '',
      apellidos: '',
      direccion: '',
    });
  });

  it('conserva la dirección vacía como cadena vacía', () => {
    const normalizado = normalizarEntrenador({
      ...datosValidos(),
      direccion: '   ',
    });
    expect(normalizado.direccion).toBe('');
  });
});
