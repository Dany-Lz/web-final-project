export const ESTADO_PROGRAMADA = 'Programada';
export const ESTADO_EN_CURSO = 'En curso';
export const ESTADO_FINALIZADA = 'Finalizada';

export const RESULTADO_PARTICIPANTE = 'Participante';
export const RESULTADO_FINALISTA = 'Finalista';
export const RESULTADO_GANADOR = 'Ganador';

export const MENSAJE_ATLETA_OBLIGATORIO = 'El atleta es obligatorio.';
export const MENSAJE_COMPETENCIA_OBLIGATORIA = 'La competencia es obligatoria.';
export const MENSAJE_FECHA_INICIO_OBLIGATORIA =
  'La fecha de inicio de la inscripción es obligatoria.';
export const MENSAJE_FECHA_INICIO_ANTERIOR =
  'La fecha de inicio de la inscripción no puede ser anterior a la fecha de inicio de la competencia.';
export const MENSAJE_FECHA_INICIO_POSTERIOR =
  'La fecha de inicio de la inscripción no puede ser posterior a la fecha de fin previsto de la competencia.';
export const MENSAJE_FECHA_FIN_ANTERIOR =
  'La fecha de fin real no puede ser anterior a la fecha de inicio de la inscripción.';
export const MENSAJE_FECHA_FIN_POSTERIOR =
  'La fecha de fin real no puede ser posterior a la fecha de fin previsto de la competencia.';
export const MENSAJE_FIN_EN_PROGRAMADA =
  'No se puede registrar fecha de fin real mientras la competencia está "Programada".';
export const MENSAJE_RESULTADO_INVALIDO =
  'El resultado debe ser "Participante", "Finalista" o "Ganador".';
export const MENSAJE_RESULTADO_SIN_FIN =
  'Para asignar resultado "Ganador" o "Finalista" debe registrar la fecha de fin real.';
export const MENSAJE_MEDALLAS_INVALIDAS =
  'La cantidad de medallas debe ser un entero mayor o igual que 0.';

const RESULTADOS = [
  RESULTADO_PARTICIPANTE,
  RESULTADO_FINALISTA,
  RESULTADO_GANADOR,
];

const CAMPOS = [
  'idAtleta',
  'idComp',
  'fechaInicioInsc',
  'fechaFinReal',
  'resultado',
  'cantMedallas',
  'ciEntrenador',
];

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

const estadoDe = (opciones = {}) =>
  normalizarTexto(opciones.competencia?.estado ?? opciones.estado);

const fechaInicioCompetencia = (opciones = {}) =>
  normalizarTexto(
    opciones.competencia?.fechaInicio ?? opciones.fechaInicioComp,
  );

const fechaFinCompetencia = (opciones = {}) =>
  normalizarTexto(opciones.competencia?.fechaFin ?? opciones.fechaFinComp);

export const esProgramada = (estado) =>
  normalizarTexto(estado) === ESTADO_PROGRAMADA;

export const puedeRegistrarFechaFin = (estado) => {
  const normalizado = normalizarTexto(estado);
  return (
    normalizado === ESTADO_EN_CURSO || normalizado === ESTADO_FINALIZADA
  );
};

export const resultadosPermitidos = (estado) =>
  esProgramada(estado) ? [RESULTADO_PARTICIPANTE] : [...RESULTADOS];

const validarAtleta = (valor) =>
  normalizarTexto(valor) ? '' : MENSAJE_ATLETA_OBLIGATORIO;

const validarCompetencia = (valor) =>
  normalizarTexto(valor) ? '' : MENSAJE_COMPETENCIA_OBLIGATORIA;

const validarFechaInicio = (valor, opciones = {}) => {
  const fechaInicio = normalizarTexto(valor);
  if (!fechaInicio) return MENSAJE_FECHA_INICIO_OBLIGATORIA;

  const inicioComp = fechaInicioCompetencia(opciones);
  if (inicioComp && fechaInicio < inicioComp) {
    return MENSAJE_FECHA_INICIO_ANTERIOR;
  }

  const finComp = fechaFinCompetencia(opciones);
  if (finComp && fechaInicio > finComp) {
    return MENSAJE_FECHA_INICIO_POSTERIOR;
  }

  return '';
};

const validarFechaFin = (valor, opciones = {}) => {
  const fechaFin = normalizarTexto(valor);
  if (!fechaFin) return '';

  if (esProgramada(estadoDe(opciones))) {
    return MENSAJE_FIN_EN_PROGRAMADA;
  }

  const fechaInicio = normalizarTexto(
    opciones.fechaInicioInsc ?? opciones.datos?.fechaInicioInsc,
  );
  if (fechaInicio && fechaFin < fechaInicio) {
    return MENSAJE_FECHA_FIN_ANTERIOR;
  }

  const finComp = fechaFinCompetencia(opciones);
  if (finComp && fechaFin > finComp) {
    return MENSAJE_FECHA_FIN_POSTERIOR;
  }

  return '';
};

const validarResultado = (valor, opciones = {}) => {
  const resultado =
    normalizarTexto(valor) || RESULTADO_PARTICIPANTE;

  if (!RESULTADOS.includes(resultado)) {
    return MENSAJE_RESULTADO_INVALIDO;
  }

  const fechaFin = normalizarTexto(
    opciones.fechaFinReal ?? opciones.datos?.fechaFinReal,
  );
  if (
    !fechaFin &&
    (resultado === RESULTADO_GANADOR || resultado === RESULTADO_FINALISTA)
  ) {
    return MENSAJE_RESULTADO_SIN_FIN;
  }

  return '';
};

const validarMedallas = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return '';

  const numero = Number(texto);
  if (!Number.isInteger(numero) || numero < 0) {
    return MENSAJE_MEDALLAS_INVALIDAS;
  }

  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  switch (campo) {
    case 'idAtleta':
      return validarAtleta(valor);
    case 'idComp':
      return validarCompetencia(valor);
    case 'fechaInicioInsc':
      return validarFechaInicio(valor, opciones);
    case 'fechaFinReal':
      return validarFechaFin(valor, opciones);
    case 'resultado':
      return validarResultado(valor, opciones);
    case 'cantMedallas':
      return validarMedallas(valor);
    case 'ciEntrenador':
      return '';
    default:
      return '';
  }
};

export const validarFormulario = (datos = {}, opciones = {}) => {
  const errores = {};
  CAMPOS.forEach((campo) => {
    const error = validarCampo(campo, datos?.[campo], {
      competencia: opciones.competencia,
      estado: opciones.estado,
      fechaInicioComp: opciones.fechaInicioComp,
      fechaFinComp: opciones.fechaFinComp,
      fechaInicioInsc: datos?.fechaInicioInsc,
      fechaFinReal: datos?.fechaFinReal,
    });
    if (error) errores[campo] = error;
  });

  const primerCampo = CAMPOS.find((campo) => errores[campo]);

  return {
    valido: primerCampo === undefined,
    errores,
    primerCampo: primerCampo ?? '',
    primerError: primerCampo ? errores[primerCampo] : '',
  };
};

export const normalizarInscripcion = (datos = {}) => {
  const medallas = normalizarTexto(datos.cantMedallas);

  return {
    idAtleta: normalizarTexto(datos.idAtleta),
    idComp: normalizarTexto(datos.idComp),
    fechaInicioInsc: normalizarTexto(datos.fechaInicioInsc) || null,
    fechaFinReal: normalizarTexto(datos.fechaFinReal) || null,
    resultado:
      normalizarTexto(datos.resultado) || RESULTADO_PARTICIPANTE,
    cantMedallas: medallas === '' ? 0 : Number(medallas),
    ciEntrenador: normalizarTexto(datos.ciEntrenador) || null,
  };
};
