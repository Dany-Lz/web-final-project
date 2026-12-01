import { describe, expect, it } from 'vitest';
import {
  normalizarCiudad,
  validarCampo,
  validarFormulario,
} from './validacionesCiudad';

describe('validarCampo id', () => {
  it('exige el ID de la ciudad', () => {
    expect(validarCampo('id', '')).toBe('El ID de la ciudad es obligatorio.');
    expect(validarCampo('id', '   ')).toBe('El ID de la ciudad es obligatorio.');
    expect(validarCampo('id', null)).toBe('El ID de la ciudad es obligatorio.');
  });

  it('exige entre 3 y 5 letras', () => {
    expect(validarCampo('id', 'BO')).toBe(
      'El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('id', 'BOGOTA')).toBe(
      'El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
    expect(validarCampo('id', 'B0G')).toBe(
      'El ID de la ciudad debe tener entre 3 y 5 letras (A-Z).',
    );
  });

  it('acepta IDs de 3 y 5 letras con minúsculas o espacios (se normalizan)', () => {
    expect(validarCampo('id', 'BOG')).toBe('');
    expect(validarCampo('id', 'BOGOT')).toBe('');
    expect(validarCampo('id', ' bog ')).toBe('');
  });
});

describe('validarCampo nombre', () => {
  it('exige el nombre de la ciudad', () => {
    expect(validarCampo('nombre', '')).toBe(
      'El nombre de la ciudad es obligatorio.',
    );
    expect(validarCampo('nombre', '   ')).toBe(
      'El nombre de la ciudad es obligatorio.',
    );
    expect(validarCampo('nombre', null)).toBe(
      'El nombre de la ciudad es obligatorio.',
    );
  });

  it('respeta la longitud de 2 a 100 caracteres tras normalizar', () => {
    expect(validarCampo('nombre', 'A')).toBe(
      'El nombre de la ciudad debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', 'Al')).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(100))).toBe('');
    expect(validarCampo('nombre', 'A'.repeat(101))).toBe(
      'El nombre de la ciudad debe tener entre 2 y 100 caracteres.',
    );
    expect(validarCampo('nombre', '  La   Paz  ')).toBe('');
  });

  it('acepta letras acentuadas, ñ, ü, espacios, guiones, apóstrofos y puntos', () => {
    expect(validarCampo('nombre', 'Côte d’Ivoire')).toBe('');
    expect(validarCampo('nombre', 'España Ü')).toBe('');
    expect(validarCampo('nombre', "Guinea-Bissau")).toBe('');
    expect(validarCampo('nombre', "San José O'Brien")).toBe('');
    expect(validarCampo('nombre', 'República. Democrática')).toBe('');
  });

  it('rechaza caracteres no permitidos', () => {
    expect(validarCampo('nombre', 'Ciudad123')).toBe(
      'El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'La/Paz')).toBe(
      'El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
    expect(validarCampo('nombre', 'Bogotá@')).toBe(
      'El nombre de la ciudad solo puede contener letras, espacios, guiones, apóstrofos o puntos.',
    );
  });

  it('exige al menos una letra', () => {
    expect(validarCampo('nombre', '- -')).toBe(
      'El nombre de la ciudad debe contener al menos una letra.',
    );
    expect(validarCampo('nombre', " . ' ")).toBe(
      'El nombre de la ciudad debe contener al menos una letra.',
    );
  });
});

describe('validarCampo país', () => {
  it('exige el país', () => {
    expect(validarCampo('idPais', '')).toBe('El país es obligatorio.');
    expect(validarCampo('idPais', '   ')).toBe('El país es obligatorio.');
    expect(validarCampo('idPais', null)).toBe('El país es obligatorio.');
  });

  it('exige exactamente 3 letras', () => {
    expect(validarCampo('idPais', 'CO')).toBe(
      'El país debe tener exactamente 3 letras (A-Z).',
    );
    expect(validarCampo('idPais', 'COLX')).toBe(
      'El país debe tener exactamente 3 letras (A-Z).',
    );
    expect(validarCampo('idPais', 'C0L')).toBe(
      'El país debe tener exactamente 3 letras (A-Z).',
    );
  });

  it('acepta el país con espacios y minúsculas (se normaliza al guardar)', () => {
    expect(validarCampo('idPais', ' col ')).toBe('');
    expect(validarCampo('idPais', 'COL')).toBe('');
  });
});

describe('validarFormulario', () => {
  it('acepta un alta válida sin errores', () => {
    const resultado = validarFormulario({
      id: 'BOG',
      nombre: 'Bogotá',
      idPais: 'COL',
    });
    expect(resultado.valido).toBe(true);
    expect(resultado.errores).toEqual({});
    expect(resultado.primerError).toBe('');
  });

  it('reporta el primer campo inválido en el orden ID, nombre y país', () => {
    const resultado = validarFormulario({ id: '', nombre: '', idPais: '' });
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('id');
    expect(resultado.primerError).toBe('El ID de la ciudad es obligatorio.');
    expect(resultado.errores.nombre).toBe(
      'El nombre de la ciudad es obligatorio.',
    );
    expect(resultado.errores.idPais).toBe('El país es obligatorio.');
  });

  it('con ID válido reporta primero el nombre', () => {
    const resultado = validarFormulario({
      id: 'BOG',
      nombre: 'A',
      idPais: 'COL',
    });
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre de la ciudad debe tener entre 2 y 100 caracteres.',
    );
  });

  it('con ID y nombre válidos reporta primero el país', () => {
    const resultado = validarFormulario({
      id: 'BOG',
      nombre: 'Bogotá',
      idPais: '',
    });
    expect(resultado.primerCampo).toBe('idPais');
    expect(resultado.primerError).toBe('El país es obligatorio.');
  });

  it('en edición ignora el ID y valida nombre y país', () => {
    const resultado = validarFormulario(
      { id: '12', nombre: 'Bogotá', idPais: 'COL' },
      { esEdicion: true },
    );
    expect(resultado.valido).toBe(true);
    expect(resultado.errores.id).toBeUndefined();
  });

  it('en edición reporta primero el nombre cuando falta', () => {
    const resultado = validarFormulario(
      { id: '12', nombre: '', idPais: 'COL' },
      { esEdicion: true },
    );
    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('nombre');
    expect(resultado.primerError).toBe(
      'El nombre de la ciudad es obligatorio.',
    );
  });
});

describe('normalizarCiudad', () => {
  it('aplica trim y mayúsculas al ID y país, y colapsa espacios del nombre', () => {
    expect(
      normalizarCiudad({ id: ' bog ', nombre: '  La   Paz  ', idPais: ' col ' }),
    ).toEqual({
      id: 'BOG',
      nombre: 'La Paz',
      idPais: 'COL',
    });
  });

  it('convierte nulos en cadenas vacías', () => {
    expect(normalizarCiudad({ id: null, nombre: null, idPais: null })).toEqual({
      id: '',
      nombre: '',
      idPais: '',
    });
  });
});
