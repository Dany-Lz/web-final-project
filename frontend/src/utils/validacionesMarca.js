export const VALOR_MAXIMO = 99999999.99;
export const PUESTO_MAXIMO = 999;

export const MENSAJE_VALOR_OBLIGATORIO = 'El valor de la marca es obligatorio.';
export const MENSAJE_VALOR_INVALIDO =
  'El valor de la marca debe ser un número mayor que 0 con hasta 2 decimales.';
export const MENSAJE_PUESTO_OBLIGATORIO = 'El puesto es obligatorio.';
export const MENSAJE_PUESTO_INVALIDO =
  'El puesto debe ser un entero entre 1 y 999.';
export const MENSAJE_FECHA_ANTERIOR =
  'La fecha de registro no puede ser anterior a la fecha de inicio de la competencia.';
export const MENSAJE_FECHA_POSTERIOR =
  'La fecha de registro no puede ser posterior a la fecha de fin previsto de la competencia.';

const CAMPOS = ['valorMarca', 'puesto', 'fechaRegMarca'];
const PATRON_VALOR = /^\d+(?:[.,]\d+)?$/;
const PATRON_ENTERO = /^\d+$/;

const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

const textoFecha = (opciones, clave, alias) =>
  normalizarTexto(opciones?.competencia?.[clave] ?? opciones?.[alias]);

export const validarValorMarca = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return MENSAJE_VALOR_OBLIGATORIO;
  if (!PATRON_VALOR.test(texto)) return MENSAJE_VALOR_INVALIDO;

  const numero = Number(texto.replace(',', '.'));
  if (!Number.isFinite(numero) || numero <= 0 || numero > VALOR_MAXIMO) {
    return MENSAJE_VALOR_INVALIDO;
  }

  if (Math.round(numero * 100) / 100 !== numero) {
    return MENSAJE_VALOR_INVALIDO;
  }

  return '';
};

export const validarPuesto = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return MENSAJE_PUESTO_OBLIGATORIO;
  if (!PATRON_ENTERO.test(texto)) return MENSAJE_PUESTO_INVALIDO;

  const numero = Number(texto);
  if (!Number.isInteger(numero) || numero < 1 || numero > PUESTO_MAXIMO) {
    return MENSAJE_PUESTO_INVALIDO;
  }

  return '';
};

export const validarFechaRegistro = (valor, opciones = {}) => {
  const fecha = normalizarTexto(valor);
  if (!fecha) return '';

  const fechaHeredada = normalizarTexto(opciones?.fechaHeredada);
  if (fechaHeredada && fecha === fechaHeredada) return '';

  const inicio = textoFecha(opciones, 'fechaInicio', 'fechaInicioComp');
  if (inicio && fecha < inicio) return MENSAJE_FECHA_ANTERIOR;

  const fin = textoFecha(opciones, 'fechaFin', 'fechaFinComp');
  if (fin && fecha > fin) return MENSAJE_FECHA_POSTERIOR;

  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  switch (campo) {
    case 'valorMarca':
      return validarValorMarca(valor);
    case 'puesto':
      return validarPuesto(valor);
    case 'fechaRegMarca':
      return validarFechaRegistro(valor, opciones);
    default:
      return '';
  }
};

export const validarFormulario = (datos = {}, opciones = {}) => {
  const valores = datos ?? {};
  const errores = {};

  CAMPOS.forEach((campo) => {
    const error = validarCampo(campo, valores[campo], opciones);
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

const convertirEnteroOpcional = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return null;
  const numero = Number(texto);
  return Number.isFinite(numero) ? numero : null;
};

const convertirDecimalOpcional = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return null;
  const numero = Number(texto.replace(',', '.'));
  return Number.isFinite(numero) ? numero : null;
};

export const normalizarMarca = (datos = {}) => {
  const valores = datos ?? {};

  return {
    idMarca: normalizarTexto(valores.idMarca) || null,
    idAtleta: normalizarTexto(valores.idAtleta),
    idComp: normalizarTexto(valores.idComp),
    idTipoPrueba: convertirEnteroOpcional(valores.idTipoPrueba),
    valorMarca: convertirDecimalOpcional(valores.valorMarca),
    puesto: convertirEnteroOpcional(valores.puesto),
    fechaRegMarca: normalizarTexto(valores.fechaRegMarca) || null,
  };
};
