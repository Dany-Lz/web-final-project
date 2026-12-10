const CAMPOS_CREACION = ['id', 'nombre', 'idCiudad'];

const CAMPOS_EDICION = ['nombre', 'idCiudad'];

const REGEX_ID = /^[A-Za-z]{3,5}$/;
const REGEX_CIUDAD = /^[A-Za-z]{3,5}$/;
const REGEX_NOMBRE = /^[\p{L} .'’-]+$/u;
const TIENE_LETRA = /\p{L}/u;

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

const colapsarEspacios = (valor) => normalizarTexto(valor).replace(/\s+/g, ' ');

const validarId = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'El ID de la sede es obligatorio.';
  if (!REGEX_ID.test(texto)) {
    return 'El ID de la sede debe tener entre 3 y 5 letras (A-Z).';
  }
  return '';
};

const validarNombre = (valor) => {
  const texto = colapsarEspacios(valor);
  if (!texto) return 'El nombre de la sede es obligatorio.';
  if (texto.length < 2 || texto.length > 100) {
    return 'El nombre de la sede debe tener entre 2 y 100 caracteres.';
  }
  if (!REGEX_NOMBRE.test(texto)) {
    return 'El nombre de la sede solo puede contener letras, espacios, guiones, apóstrofos o puntos.';
  }
  if (!TIENE_LETRA.test(texto)) {
    return 'El nombre de la sede debe contener al menos una letra.';
  }
  return '';
};

const validarCiudad = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'La ciudad es obligatoria.';
  if (!REGEX_CIUDAD.test(texto)) {
    return 'La ciudad debe tener entre 3 y 5 letras (A-Z).';
  }
  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  const esEdicion = Boolean(opciones.esEdicion);

  switch (campo) {
    case 'id':
      return esEdicion ? '' : validarId(valor);
    case 'nombre':
      return validarNombre(valor);
    case 'idCiudad':
    case 'ciudad':
      return validarCiudad(valor);
    default:
      return '';
  }
};

export const validarFormulario = (datos, opciones = {}) => {
  const esEdicion = Boolean(opciones.esEdicion);
  const campos = esEdicion ? CAMPOS_EDICION : CAMPOS_CREACION;

  const errores = {};
  campos.forEach((campo) => {
    const error = validarCampo(campo, datos?.[campo], { esEdicion });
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

export const normalizarSede = (datos = {}) => ({
  ...datos,
  id: normalizarTexto(datos.id).toUpperCase(),
  nombre: colapsarEspacios(datos.nombre),
  idCiudad: normalizarTexto(datos.idCiudad).toUpperCase(),
});
