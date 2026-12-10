import { describe, expect, it } from 'vitest';
import {
  normalizarSede,
  validarCampo,
  validarFormulario,
} from './validacionesSede';

describe('validarCampo id', () => {
  it('exige el ID de la sede', () => {
    expect(validarCampo('id', '')).toBe('El ID de la sede es obligatorio.');
    expect(validarCampo('id', '   ')).toBe('El ID de la sede es obligatorio.');
    expect(validarCampo('id', null)).toBe('El ID de la sede es obligatorio.');
  });

  it('exige entre 3 y 5 letras', () => {
    expect(validarCampo('id', 'ES')).toBe(
      'El ID de la sede debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('id', 'ESTAD')).toBe('');
    expect(validarCampo('id', 'ESTADO')).toBe(
      'El ID de la sede debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('id', 'E5T')).toBe(
      'El ID de la sede debe tener entre 3 y 5 letras (A-Z).',
    );
  });

  it('acepta IDs de 3 y 5 letras con minúsculas o espacios', () => {
    expect(validarCampo('id', 'EST')).toBe('');
    expect(validarCampo('id', 'ESTAD')).toBe('');
    expect(validarCampo('id', ' est ')).toBe('');
  });

  it('en edición no valida el ID', () => {
    expect(validarCampo('id', '', { esEdicion: true })).toBe('');
    expect(validarCampo('id', 'E', { esEdicion: true })).toBe('');
  });
});

describe('validarCampo nombre', () => {
  it('exige el nombre de la sede', () => {
    expect(validarCampo('nombre', '')).toBe(
      'El nombre de la sede es obligatorio.',
    );
    expect(validarCampo('nombre', '   ')).toBe(
      'El nombre de la sede es obligatorio.',
    );
    expect(validarCampo('nombre', null)).toBe(
      'El nombre de la sede es obligatorio.',
    );
  });

  it('respeta la longitud de 2 a 100 caracteres tras normalizar', () => {
    expect(validarCampo('nombre', 'A')).toBe(
      'El nombre de la sede debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', 'Al')).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(100))).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(101))).toBe(
      'El nombre de la sede debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', '  Estadio   Nacional  ')).toBe('');
  });

  it('acepta letras acentuadas, ñ, ü, espacios, guiones, apóstrofos y puntos', () => {
    expect(validarCampo('nombre', 'Estadio Ñandú Güira')).toBe('');
    expect(validarCampo('nombre', 'Côte d’Ivoire')).toBe('');
    expect(validarCampo('nombre', 'Estadio-José')).toBe('');
    expect(validarCampo('nombre', "Estadio O'Brien")).toBe('');
    expect(validarCampo('nombre', 'Estadio. Nacional')).toBe('');
  });

  it('rechaza caracteres no permitidos', () => {
    expect(validarCampo('nombre', 'Estadio123')).toBe(
      'El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'Estadio/Nacional')).toBe(
      'El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'Estadio@')).toBe(
      'El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
  });

  it('exige al menos una letra', () => {
    expect(validarCampo('nombre', '- -')).toBe(
      'El nombre de la sede debe contener al menos una letra.',
    );
    expect(validarCampo('nombre', " . ' ")).toBe(
      'El nombre de la sede debe contener al menos una letra.',
    );
  });
});

describe('validarCampo ciudad', () => {
  it('exige la ciudad', () => {
    expect(validarCampo('idCiudad', '')).toBe('La ciudad es obligatoria.');
    expect(validarCampo('idCiudad', '   ')).toBe('La ciudad es obligatoria.');
    expect(validarCampo('idCiudad', null)).toBe('La ciudad es obligatoria.');
  });

  it('exige entre 3 y 5 letras', () => {
    expect(validarCampo('idCiudad', 'BO')).toBe(
      'La ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('idCiudad', 'BOG')).toBe('');
    expect(validarCampo('idCiudad', 'BOGOT')).toBe('');
    expect(validarCampo('idCiudad', 'BOGOTA')).toBe(
      'La ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('idCiudad', 'B0G')).toBe(
      'La ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
  });

  it('acepta la ciudad con espacios y minúsculas', () => {
    expect(validarCampo('ciudad', ' bog ')).toBe('');
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario({
      id: 'EST',
      nombre: 'Estadio',
      idCiudad: 'BOG',
    });
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerError).toBe('');
  });

  it('reporta el primer campo inválido en el orden ID, nombre y ciudad', () => {
    const resultado = validarFormulario({
      id: '',
      nombre: '',
      idCiudad: '',
    });
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('id');
    expect(resultado.primerError).toBe('El ID de la sede es obligatorio.');
    expect(resultado.errores.nombre).toBe(
      'El nombre de la sede es obligatorio.',
    );
    expect(resultado.errores.idCiudad).toBe('La ciudad es obligatoria.');
  });

  it('con ID válido reporta primero el nombre', () => {
    const resultado = validarFormulario({
      id: 'EST',
      nombre: 'A',
      idCiudad: 'BOG',
    });
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre de la sede debe tener entre 2 y 100 caracteres.',
    );
  });

  it('con ID y nombre válidos reporta primero la ciudad', () => {
    const resultado = validarFormulario({
      id: 'EST',
      nombre: 'Estadio',
      idCiudad: '',
    });
    expect(resultado.primerCampo).toBe('idCiudad');
    expect(resultado.primerError).toBe('La ciudad es obligatoria.');
  });

  it('en edición ignora el ID y valida nombre y ciudad', () => {
    const resultado = validarFormulario(
      { id: 'X', nombre: 'Estadio', idCiudad: 'BOG' },
      { esEdicion: true },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores.id).toBeUndefined();
  });

  it('en edición reporta primero el nombre cuando falta', () => {
    const resultado = validarFormulario(
      { id: 'X', nombre: '', idCiudad: 'BOG' },
      { esEdicion: true },
    );
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre de la sede es obligatorio.',
    );
  });
});

describe('normalizarSede', () => {
  it('aplica trim y mayúsculas al ID y ciudad, y colapsa espacios del nombre', () => {
    expect(
      normalizarSede({ id: ' est ', nombre: '  Estadio   Nacional  ', idCiudad: ' bog ' }),
    ).toEqual({
      id: 'EST',
      nombre: 'Estadio Nacional',
      idCiudad: 'BOG',
    });
  });

  it('convierte nulos en cadenas vacías', () => {
    expect(normalizarSede({ id: null, nombre: null, idCiudad: null })).toEqual({
      id: '',
      nombre: '',
      idCiudad: '',
    });
  });
});
