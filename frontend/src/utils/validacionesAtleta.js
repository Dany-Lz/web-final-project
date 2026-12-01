export const CATEGORIAS = ['Principiante', 'Amateur', 'Profesional'];

export const SEXOS = ['M', 'F'];

const CAMPOS_CREACION = [
  'numId',
  'nombre',
  'apellidos',
  'fechaNacimiento',
  'sexo',
  'contacto',
  'categoria',
  'idPais',
];

const CAMPOS_EDICION = [
  'nombre',
  'apellidos',
  'fechaNacimiento',
  'sexo',
  'contacto',
  'categoria',
  'idPais',
];

const REGEX_NOMBRE = /^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ\s]+$/;
const REGEX_CONTACTO = /^[0-9()+\s-]+$/;

export const normalizarTexto = (valor) =>
  valor === null || valor === undefined ? '' : String(valor).trim();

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

const fechaDesdeIso = (valor) => {
  if (typeof valor !== 'string') return null;
  const coincidencia = /^(\d{4})-(\d{2})-(\d{2})$/.exec(valor.trim());
  if (!coincidencia) return null;
  return fechaDesdePartes(
    Number(coincidencia[1]),
    Number(coincidencia[2]),
    Number(coincidencia[3]),
  );
};

const soloFecha = (fecha) =>
  new Date(fecha.getFullYear(), fecha.getMonth(), fecha.getDate());

const esFutura = (fecha, hoy) => soloFecha(fecha).getTime() > soloFecha(hoy).getTime();

const edadEnAnios = (fechaNacimiento, hoy) => {
  let edad = hoy.getFullYear() - fechaNacimiento.getFullYear();
  const mes = hoy.getMonth() - fechaNacimiento.getMonth();
  if (mes < 0 || (mes === 0 && hoy.getDate() < fechaNacimiento.getDate())) {
    edad -= 1;
  }
  return edad;
};

const interpretarAnioId = (yy, hoy) => {
  const candidato = 2000 + yy;
  return candidato <= hoy.getFullYear() ? candidato : 1900 + yy;
};

const validarId = (valor, hoy) => {
  if (valor === null || valor === undefined || String(valor) === '') {
    return 'El ID es obligatorio.';
  }

  const id = String(valor);
  if (id.length !== 11) return 'El ID debe tener exactamente 11 dígitos.';
  if (!/^\d{11}$/.test(id)) return 'El ID solo puede contener números.';

  const anio = interpretarAnioId(Number(id.slice(0, 2)), hoy);
  const mes = Number(id.slice(2, 4));
  const dia = Number(id.slice(4, 6));
  const fecha = fechaDesdePartes(anio, mes, dia);

  if (!fecha) return 'El ID no contiene una fecha válida.';
  if (esFutura(fecha, hoy)) return 'La fecha del ID no puede ser futura.';
  return '';
};

const validarNombre = (valor, etiqueta, plural = false) => {
  const texto = normalizarTexto(valor);
  const verbo = plural ? 'son' : 'es';
  const verboDeben = plural ? 'deben' : 'debe';
  const verboPueden = plural ? 'pueden' : 'puede';

  if (!texto) return `${etiqueta} ${verbo} obligatorio${plural ? 's' : ''}.`;
  if (texto.length < 2) {
    return `${etiqueta} ${verboDeben} tener al menos 2 letras.`;
  }
  if (texto.length > 50) {
    return `${etiqueta} no ${verboPueden} superar los 50 caracteres.`;
  }
  if (!REGEX_NOMBRE.test(texto)) {
    return `${etiqueta} solo ${verboPueden} contener letras y espacios.`;
  }
  return '';
};

const validarFechaNacimiento = (valor, hoy) => {
  if (!normalizarTexto(valor)) return 'La fecha de nacimiento es obligatoria.';

  const fecha = fechaDesdeIso(valor);
  if (!fecha) return 'La fecha de nacimiento no es válida.';
  if (esFutura(fecha, hoy)) return 'La fecha de nacimiento no puede ser futura.';

  const edad = edadEnAnios(fecha, hoy);
  if (edad < 15) return 'El atleta debe tener al menos 15 años.';
  if (edad > 100) return 'Verifique la fecha, la edad no puede superar los 100 años.';
  return '';
};

const validarSexo = (valor) => {
  const texto = normalizarTexto(valor).toUpperCase();
  if (!texto) return 'El sexo es obligatorio.';
  if (!SEXOS.includes(texto)) return 'El sexo debe ser M o F.';
  return '';
};

const validarContacto = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'El contacto es obligatorio.';
  if (texto.length < 5 || texto.length > 20) {
    return 'El contacto debe tener entre 5 y 20 caracteres.';
  }
  if (!REGEX_CONTACTO.test(texto)) {
    return 'El contacto solo puede contener números, guiones, paréntesis, espacios o +.';
  }
  if (!/\d/.test(texto)) return 'El contacto debe incluir al menos un número.';
  return '';
};

const validarCategoria = (valor) => {
  const texto = normalizarTexto(valor);
  if (!texto) return 'La categoría es obligatoria.';
  if (!CATEGORIAS.includes(texto)) {
    return 'La categoría debe ser Principiante, Amateur o Profesional.';
  }
  return '';
};

const validarPais = (valor) => {
  if (!normalizarTexto(valor)) return 'Debe seleccionar un país.';
  return '';
};

export const validarCampo = (campo, valor, opciones = {}) => {
  const hoy = opciones.hoy ?? new Date();

  switch (campo) {
    case 'numId':
      return validarId(valor, hoy);
    case 'nombre':
      return validarNombre(valor, 'El nombre');
    case 'apellidos':
      return validarNombre(valor, 'Los apellidos', true);
    case 'fechaNacimiento':
      return validarFechaNacimiento(valor, hoy);
    case 'sexo':
      return validarSexo(valor);
    case 'contacto':
      return validarContacto(valor);
    case 'categoria':
      return validarCategoria(valor);
    case 'idPais':
      return validarPais(valor);
    default:
      return '';
  }
};

export const validarFormulario = (datos, opciones = {}) => {
  const hoy = opciones.hoy ?? new Date();
  const esEdicion = Boolean(opciones.esEdicion);
  const campos = esEdicion ? CAMPOS_EDICION : CAMPOS_CREACION;

  const errores = {};
  campos.forEach((campo) => {
    const error = validarCampo(campo, datos?.[campo], { hoy });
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

export const normalizarAtleta = (datos = {}) => ({
  ...datos,
  nombre: normalizarTexto(datos.nombre),
  apellidos: normalizarTexto(datos.apellidos),
  contacto: normalizarTexto(datos.contacto),
  categoria: normalizarTexto(datos.categoria),
  sexo: normalizarTexto(datos.sexo).toUpperCase(),
});
