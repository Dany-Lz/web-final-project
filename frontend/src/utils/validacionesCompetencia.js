const CAMPOS_COMPLETOS = ['nombre', 'fechaInicio', 'fechaFin', 'idSede'];

const CAMPOS_SOLO_NOMBRE = ['nombre'];

export const ESTADO_PROGRAMADA = 'Programada';

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

const validarNombre = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto || texto.length > 100) {
    return 'El nombre de la competencia debe tener entre 1 y 100 caracteres.';
  }
  return '';
};

const validarFechaInicio = (valor) => {
  if (!normalizarTexto(valor)) return 'La fecha de inicio es obligatoria.';
  return '';
};

const validarFechaFin = (valor, fechaInicio) => {
  const fechaFin = normalizarTexto(valor);
  if (!fechaFin) return 'La fecha de fin previsto es obligatoria.';

  const inicio = normalizarTexto(fechaInicio);
  if (inicio && fechaFin < inicio) {
    return 'La fecha de fin previsto no puede ser anterior a la fecha de inicio.';
  }
  return '';
};

const validarSede = (valor) => {
  if (!normalizarTexto(valor)) return 'La sede es obligatoria.';
  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  switch (campo) {
    case 'nombre':
      return validarNombre(valor);
    case 'fechaInicio':
      return validarFechaInicio(valor);
    case 'fechaFin':
      return validarFechaFin(valor, opciones.fechaInicio);
    case 'idSede':
    case 'sede':
      return validarSede(valor);
    default:
      return '';
  }
};

export const validarFormulario = (datos = {}, opciones = {}) => {
  const esEdicion = Boolean(opciones.esEdicion);
  const soloNombre =
    esEdicion &&
    opciones.estado !== undefined &&
    opciones.estado !== ESTADO_PROGRAMADA;
  const campos = soloNombre ? CAMPOS_SOLO_NOMBRE : CAMPOS_COMPLETOS;

  const errores = {};
  campos.forEach((campo) => {
    const error = validarCampo(campo, datos?.[campo], {
      fechaInicio: datos?.fechaInicio,
    });
    if (error) errores[campo] = error;
  });

  const primerCampo = campos.find((campo) => errores[campo]);

  return {
    valido: primerCampo === undefined,
    errores,
    primerCampo: primerCampo ?? '',
    primerError: primerCampo ? errores[primerCampo] : '',
  };
};

export const normalizarCompetencia = (datos = {}) => ({
  ...datos,
  nombre: normalizarTexto(datos.nombre),
  fechaInicio: normalizarTexto(datos.fechaInicio),
  fechaFin: normalizarTexto(datos.fechaFin),
  idSede: normalizarTexto(datos.idSede).toUpperCase(),
});
