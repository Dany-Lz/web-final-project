const CAMPOS_ALTA = ['ci', 'nombre', 'apellidos', 'direccion'];

const CAMPOS_EDICION = ['nombre', 'apellidos', 'direccion'];

const REGEX_NOMBRE = /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ ]+$/;

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

export const colapsarEspacios = (valor) =>
  normalizarTexto(valor).replace(/\s+/g, ' ');

const fechaDesdePartes = (anio, mes, dia) => {
  if (mes < 1 || mes > 12 || dia < 1 || dia > 31) return null;
  const fecha = new Date(anio, mes - 1, dia);
  if (
    fecha.getFullYear() !== anio ||
    fecha.getMonth() !== mes - 1 ||
    fecha.getDate() !== dia
  ) {
    return null;
  }
  return fecha;
};

const soloFecha = (fecha) =>
  new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());

const esFutura = (fecha, hoy) => soloFecha(fecha).getTime() > soloFecha(hoy).getTime();

const interpretarAnioCi = (yy, hoy) => {
  const candidato = 2000 + yy;
  return candidato <= hoy.getFullYear() ? candidato : 1900 + yy;
};

const validarCi = (valor, hoy, esEdicion) => {
  if (esEdicion) return '';

  const ci = normalizarTexto(valor);
  if (!ci) return 'El CI del entrenador es obligatorio.';
  if (!/^\d{11}$/.test(ci)) {
    return 'El CI del entrenador debe tener 11 dígitos.';
  }

  const anio = interpretarAnioCi(Number(ci.slice(0, 2)), hoy);
  const mes = Number(ci.slice(2, 4));
  const dia = Number(ci.slice(4, 6));
  const fecha = fechaDesdePartes(anio, mes, dia);

  if (!fecha) return 'El CI del entrenador no contiene una fecha válida.';
  if (esFutura(fecha, hoy)) {
    return 'El CI del entrenador no puede corresponder a una fecha futura.';
  }
  return '';
};

const validarNombre = (valor, etiqueta, plural = false) => {
  const texto = colapsarEspacios(valor);

  if (!texto) {
    return plural
      ? `${etiqueta} son obligatorios.`
      : `${etiqueta} es obligatorio.`;
  }
  if (texto.length < 2 || texto.length > 50) {
    return plural
      ? `${etiqueta} deben tener entre 2 y 50 caracteres.`
      : `${etiqueta} debe tener entre 2 y 50 caracteres.`;
  }
  if (!REGEX_NOMBRE.test(texto)) {
    return plural
      ? `${etiqueta} solo pueden contener letras y espacios.`
      : `${etiqueta} solo puede contener letras y espacios.`;
  }
  return '';
};

const validarNombreEntrenador = (valor) =>
  validarNombre(valor, 'El nombre del entrenador');

const validarApellidosEntrenador = (valor) =>
  validarNombre(valor, 'Los apellidos del entrenador', true);

const validarDireccion = (valor) => {
  const texto = normalizarTexto(valor);
  if (texto.length > 200) {
    return 'La dirección no puede superar los 200 caracteres.';
  }
  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  const hoy = opciones.hoy ?? new Date();
  const esEdicion = Boolean(opciones.esEdicion);

  switch (campo) {
    case 'ci':
      return validarCi(valor, hoy, esEdicion);
    case 'nombre':
      return validarNombreEntrenador(valor);
    case 'apellidos':
      return validarApellidosEntrenador(valor);
    case 'direccion':
      return validarDireccion(valor);
    default:
      return '';
  }
};

export const validarFormulario = (datos, opciones = {}) => {
  const hoy = opciones.hoy ?? new Date();
  const esEdicion = Boolean(opciones.esEdicion);
  const campos = esEdicion ? CAMPOS_EDICION : CAMPOS_ALTA;

  const errores = {};
  campos.forEach((campo) => {
    const error = validarCampo(campo, datos?.[campo], { hoy, esEdicion });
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

export const normalizarEntrenador = (datos = {}) => ({
  ...datos,
  ci: normalizarTexto(datos.ci),
  nombre: colapsarEspacios(datos.nombre),
  apellidos: colapsarEspacios(datos.apellidos),
  direccion: normalizarTexto(datos.direccion),
});
