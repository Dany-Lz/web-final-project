import { describe, expect, it } from 'vitest';
import {
  MENSAJE_ATLETA_OBLIGATORIO,
  MENSAJE_COMPETENCIA_OBLIGATORIA,
  MENSAJE_FECHA_FIN_ANTERIOR,
  MENSAJE_FECHA_FIN_POSTERIOR,
  MENSAJE_FECHA_INICIO_ANTERIOR,
  MENSAJE_FECHA_INICIO_OBLIGATORIA,
  MENSAJE_FECHA_INICIO_POSTERIOR,
  MENSAJE_FIN_EN_PROGRAMADA,
  MENSAJE_MEDALLAS_INVALIDAS,
  MENSAJE_RESULTADO_INVALIDO,
  MENSAJE_RESULTADO_SIN_FIN,
  normalizarInscripcion,
  puedeRegistrarFechaFin,
  resultadosPermitidos,
  validarCampo,
  validarFormulario,
} from './validacionesInscripcion';

const COMPETENCIA_PROGRAMADA = {
  estado: 'Programada',
  fechaInicio: '2026-10-05',
  fechaFin: '2026-10-10',
};

const COMPETENCIA_EN_CURSO = {
  estado: 'En curso',
  fechaInicio: '2026-10-05',
  fechaFin: '2026-10-10',
};

const datosValidos = () => ({
  idAtleta: '95051200123',
  idComp: 'C004',
  fechaInicioInsc: '2026-10-05',
  fechaFinReal: '2026-10-06',
  resultado: 'Ganador',
  cantMedallas: 2,
  ciEntrenador: '',
});

describe('validarCampo obligatorios', () => {
  it('exige atleta y competencia', () => {
    expect(validarCampo('idAtleta', '')).toBe(MENSAJE_ATLETA_OBLIGATORIO);
    expect(validarCampo('idAtleta', '   ')).toBe(MENSAJE_ATLETA_OBLIGATORIO);
    expect(validarCampo('idAtleta', '95051200123')).toBe('');
    expect(validarCampo('idComp', '')).toBe(MENSAJE_COMPETENCIA_OBLIGATORIA);
    expect(validarCampo('idComp', '  ')).toBe(MENSAJE_COMPETENCIA_OBLIGATORIA);
    expect(validarCampo('idComp', 'C003')).toBe('');
  });
});

describe('validarCampo fechaInicioInsc', () => {
  it('exige la fecha de inicio', () => {
    expect(validarCampo('fechaInicioInsc', '')).toBe(
      MENSAJE_FECHA_INICIO_OBLIGATORIA,
    );
    expect(validarCampo('fechaInicioInsc', '  ')).toBe(
      MENSAJE_FECHA_INICIO_OBLIGATORIA,
    );
    expect(validarCampo('fechaInicioInsc', null)).toBe(
      MENSAJE_FECHA_INICIO_OBLIGATORIA,
    );
  });

  it('rechaza fechas fuera del rango de la competencia', () => {
    expect(
      validarCampo('fechaInicioInsc', '2026-10-04', {
        competencia: COMPETENCIA_PROGRAMADA,
      }),
    ).toBe(MENSAJE_FECHA_INICIO_ANTERIOR);

    expect(
      validarCampo('fechaInicioInsc', '2026-10-11', {
        competencia: COMPETENCIA_PROGRAMADA,
      }),
    ).toBe(MENSAJE_FECHA_INICIO_POSTERIOR);
  });

  it('acepta los límites inclusive y omite comparaciones sin fechas', () => {
    expect(
      validarCampo('fechaInicioInsc', '2026-10-05', {
        competencia: COMPETENCIA_PROGRAMADA,
      }),
    ).toBe('');
    expect(
      validarCampo('fechaInicioInsc', '2026-10-10', {
        competencia: COMPETENCIA_PROGRAMADA,
      }),
    ).toBe('');
    expect(
      validarCampo('fechaInicioInsc', '2030-01-01', {
        competencia: { estado: 'Programada' },
      }),
    ).toBe('');
  });
});

describe('validarCampo fechaFinReal', () => {
  it('acepta la fecha de fin vacía', () => {
    expect(validarCampo('fechaFinReal', '')).toBe('');
    expect(
      validarCampo('fechaFinReal', '  ', { estado: 'Programada' }),
    ).toBe('');
  });

  it('rechaza fecha de fin con competencia Programada', () => {
    expect(
      validarCampo('fechaFinReal', '2026-10-06', {
        competencia: COMPETENCIA_PROGRAMADA,
      }),
    ).toBe(MENSAJE_FIN_EN_PROGRAMADA);
  });

  it('rechaza fechas de fin fuera del rango permitido', () => {
    expect(
      validarCampo('fechaFinReal', '2026-10-04', {
        competencia: COMPETENCIA_EN_CURSO,
        fechaInicioInsc: '2026-10-05',
      }),
    ).toBe(MENSAJE_FECHA_FIN_ANTERIOR);

    expect(
      validarCampo('fechaFinReal', '2026-10-11', {
        competencia: COMPETENCIA_EN_CURSO,
        fechaInicioInsc: '2026-10-05',
      }),
    ).toBe(MENSAJE_FECHA_FIN_POSTERIOR);
  });

  it('acepta los límites inclusive', () => {
    expect(
      validarCampo('fechaFinReal', '2026-10-05', {
        competencia: COMPETENCIA_EN_CURSO,
        fechaInicioInsc: '2026-10-05',
      }),
    ).toBe('');
    expect(
      validarCampo('fechaFinReal', '2026-10-10', {
        competencia: COMPETENCIA_EN_CURSO,
        fechaInicioInsc: '2026-10-05',
      }),
    ).toBe('');
  });
});

describe('validarCampo resultado', () => {
  it('usa Participante por defecto y acepta los valores permitidos', () => {
    expect(validarCampo('resultado', '')).toBe('');
    expect(validarCampo('resultado', '  ')).toBe('');
    expect(validarCampo('resultado', 'Participante')).toBe('');
    expect(validarCampo('resultado', 'Ganador', {
      fechaFinReal: '2026-10-06',
    })).toBe('');
    expect(validarCampo('resultado', 'Finalista', {
      fechaFinReal: '2026-10-06',
    })).toBe('');
  });

  it('rechaza resultados fuera del conjunto permitido', () => {
    expect(validarCampo('resultado', 'Empate')).toBe(
      MENSAJE_RESULTADO_INVALIDO,
    );
  });

  it('exige fecha de fin para Ganador y Finalista', () => {
    expect(validarCampo('resultado', 'Ganador')).toBe(
      MENSAJE_RESULTADO_SIN_FIN,
    );
    expect(validarCampo('resultado', 'Finalista', { fechaFinReal: '' })).toBe(
      MENSAJE_RESULTADO_SIN_FIN,
    );
    expect(validarCampo('resultado', 'Participante')).toBe('');
  });
});

describe('validarCampo cantMedallas', () => {
  it('acepta vacío, cero y enteros positivos', () => {
    expect(validarCampo('cantMedallas', '')).toBe('');
    expect(validarCampo('cantMedallas', '0')).toBe('');
    expect(validarCampo('cantMedallas', 3)).toBe('');
  });

  it('rechaza negativos, decimales y texto', () => {
    expect(validarCampo('cantMedallas', -1)).toBe(MENSAJE_MEDALLAS_INVALIDAS);
    expect(validarCampo('cantMedallas', '-2')).toBe(
      MENSAJE_MEDALLAS_INVALIDAS,
    );
    expect(validarCampo('cantMedallas', '1.5')).toBe(
      MENSAJE_MEDALLAS_INVALIDAS,
    );
    expect(validarCampo('cantMedallas', 'dos')).toBe(
      MENSAJE_MEDALLAS_INVALIDAS,
    );
  });
});

describe('validarFormulario', () => {
  it('acepta un formulario válido en competencia En curso', () => {
    const resultado = validarFormulario(datosValidos(), {
      competencia: COMPETENCIA_EN_CURSO,
    });

    expect(resultado).toEqual({
      valido: true,
      errores: {},
      primerCampo: '',
      primerError: '',
    });
  });

  it('respeta el orden de validación del servidor', () => {
    const resultado = validarFormulario(
      {
        idAtleta: '',
        idComp: '',
        fechaInicioInsc: '',
        fechaFinReal: '',
        resultado: 'Empate',
        cantMedallas: -1,
        ciEntrenador: '',
      },
      { competencia: COMPETENCIA_EN_CURSO },
    );

    expect(resultado.valido).toBe(false);
    expect(resultado.primerCampo).toBe('idAtleta');
    expect(resultado.primerError).toBe(MENSAJE_ATLETA_OBLIGATORIO);
    expect(resultado.errores.idComp).toBe(MENSAJE_COMPETENCIA_OBLIGATORIA);
    expect(resultado.errores.fechaInicioInsc).toBe(
      MENSAJE_FECHA_INICIO_OBLIGATORIA,
    );
    expect(resultado.errores.resultado).toBe(MENSAJE_RESULTADO_INVALIDO);
    expect(resultado.errores.cantMedallas).toBe(MENSAJE_MEDALLAS_INVALIDAS);
  });

  it('valida la combinación de fecha fin y estado con los datos del formulario', () => {
    const resultado = validarFormulario(
      {
        ...datosValidos(),
        fechaFinReal: '2026-10-06',
      },
      { competencia: COMPETENCIA_PROGRAMADA },
    );

    expect(resultado.valido).toBe(false);
    expect(resultado.errores.fechaFinReal).toBe(MENSAJE_FIN_EN_PROGRAMADA);
  });

  it('aplica las reglas de fecha de inicio con el rango de la competencia', () => {
    const resultado = validarFormulario(
      { ...datosValidos(), fechaInicioInsc: '2026-10-01' },
      { competencia: COMPETENCIA_EN_CURSO },
    );

    expect(resultado.errores.fechaInicioInsc).toBe(
      MENSAJE_FECHA_INICIO_ANTERIOR,
    );
  });
});

describe('normalizarInscripcion', () => {
  it('recorta textos y aplica los valores por defecto', () => {
    expect(
      normalizarInscripcion({
        idAtleta: ' 95051200123 ',
        idComp: ' C003 ',
        fechaInicioInsc: ' 2026-10-05 ',
        fechaFinReal: '   ',
        resultado: '  ',
        cantMedallas: '',
        ciEntrenador: '   ',
        estaCompleta: true,
      }),
    ).toEqual({
      idAtleta: '95051200123',
      idComp: 'C003',
      fechaInicioInsc: '2026-10-05',
      fechaFinReal: null,
      resultado: 'Participante',
      cantMedallas: 0,
      ciEntrenador: null,
    });
  });

  it('convierte medallas y conserva la fecha de fin informada', () => {
    const resultado = normalizarInscripcion({
      idAtleta: '95051200123',
      idComp: 'C003',
      fechaInicioInsc: '2026-10-05',
      fechaFinReal: '2026-10-06',
      resultado: '  Ganador  ',
      cantMedallas: '2',
      ciEntrenador: ' 75031000001 ',
    });

    expect(resultado.fechaFinReal).toBe('2026-10-06');
    expect(resultado.resultado).toBe('Ganador');
    expect(resultado.cantMedallas).toBe(2);
    expect(resultado.ciEntrenador).toBe('75031000001');
  });
});

describe('reglas según estado', () => {
  it('solo permite Participante en Programada', () => {
    expect(resultadosPermitidos('Programada')).toEqual(['Participante']);
  });

  it('permite todos los resultados en otros estados', () => {
    expect(resultadosPermitidos('En curso')).toEqual([
      'Participante',
      'Finalista',
      'Ganador',
    ]);
    expect(resultadosPermitidos('Finalizada')).toEqual([
      'Participante',
      'Finalista',
      'Ganador',
    ]);
  });

  it('solo habilita la fecha de fin en En curso o Finalizada', () => {
    expect(puedeRegistrarFechaFin('Programada')).toBe(false);
    expect(puedeRegistrarFechaFin('En curso')).toBe(true);
    expect(puedeRegistrarFechaFin('Finalizada')).toBe(true);
    expect(puedeRegistrarFechaFin('')).toBe(false);
  });
});
