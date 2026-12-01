const CAMPOS_CREACION = ['id', 'nombre'];

const CAMPOS_EDICION = ['nombre'];

const REGEX_ID = /^[A-Za-z]{3}$/;
const REGEX_NOMBRE = /^[\p{L} .'’-]+$/u;

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

const validarId = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'El ID del país es obligatorio.';
  if (!REGEX_ID.test(texto)) {
    return 'El ID del país debe tener exactamente 3 letras (A-Z).';
  }
  return '';
};

const validarNombre = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'El nombre del país es obligatorio.';
  if (texto.length < 2 || texto.length > 100) {
    return 'El nombre del país debe tener entre 2 y 100 caracteres.';
  }
  if (!REGEX_NOMBRE.test(texto)) {
    return 'El nombre del país solo puede contener letras, espacios, guiones, apóstrofos o puntos.';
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

export const normalizarPais = (datos = {}) => ({
  ...datos,
  id: normalizarTexto(datos.id).toUpperCase(),
  nombre: normalizarTexto(datos.nombre),
});
