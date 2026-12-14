export const VALOR_AUSENTE = '—';

export const formatearFecha = (valor) => {
  if (valor === null || valor === undefined || valor === '') {
    return VALOR_AUSENTE;
  }

  if (valor instanceof Date) {
    if (Number.isNaN(valor.getTime())) return VALOR_AUSENTE;
    const dia = String(valor.getDate()).padStart(2, '0');
    const mes = String(valor.getMonth() + 1).padStart(2, '0');
    return `${dia}/${mes}/${valor.getFullYear()}`;
  }

  const soloFecha = String(valor).trim().split('T')[0];
  const partes = soloFecha.split('-');
  if (partes.length !== 3) return VALOR_AUSENTE;

  const [anio, mes, dia] = partes;
  if (!/^\d{4}$/.test(anio) || !/^\d{1,2}$/.test(mes) || !/^\d{1,2}$/.test(dia)) {
    return VALOR_AUSENTE;
  }
  return `${dia.padStart(2, '0')}/${mes.padStart(2, '0')}/${anio}`;
};

export const formatearFechaHora = (fecha = new Date()) => {
  const valor = fecha instanceof Date ? fecha : new Date(fecha);
  if (Number.isNaN(valor.getTime())) return VALOR_AUSENTE;

  const dia = String(valor.getDate()).padStart(2, '0');
  const mes = String(valor.getMonth() + 1).padStart(2, '0');
  const anio = valor.getFullYear();
  const hora = String(valor.getHours()).padStart(2, '0');
  const minuto = String(valor.getMinutes()).padStart(2, '0');
  return `${dia}/${mes}/${anio} ${hora}:${minuto}`;
};

export const formatearValor = (valor) => {
  if (valor === null || valor === undefined || valor === '') {
    return VALOR_AUSENTE;
  }
  const numero = Number(valor);
  if (!Number.isFinite(numero)) return VALOR_AUSENTE;
  return numero.toFixed(2).replace('.', ',');
};

export const formatearMedallas = (valor) => {
  if (valor === null || valor === undefined || valor === '') {
    return VALOR_AUSENTE;
  }
  const numero = Number(valor);
  if (!Number.isFinite(numero)) return VALOR_AUSENTE;
  return String(Math.trunc(numero));
};

export const formatearPuesto = (puesto) => {
  if (puesto === null || puesto === undefined || puesto === '') {
    return VALOR_AUSENTE;
  }
  const numero = Number(puesto);
  if (!Number.isFinite(numero)) return VALOR_AUSENTE;
  return String(Math.trunc(numero));
};

export const formatearVariacion = (variacion) => {
  if (variacion === null || variacion === undefined || variacion === '') {
    return VALOR_AUSENTE;
  }
  const numero = Number(variacion);
  if (!Number.isFinite(numero)) return VALOR_AUSENTE;

  const texto = Math.abs(numero).toFixed(2).replace('.', ',');
  if (numero > 0) return `+${texto}`;
  if (numero < 0) return `-${texto}`;
  return texto;
};

const texto = (valor) => (typeof valor === 'string' ? valor.trim() : '');

export const etiquetaCompetencia = (competencia) => {
  if (competencia === null || competencia === undefined) {
    return 'Todas las competencias';
  }
  const nombre = typeof competencia === 'string'
    ? texto(competencia)
    : texto(competencia.nombreComp) || texto(competencia.nombre);
  return nombre || 'Todas las competencias';
};

export const etiquetaAtleta = (atleta) => {
  if (atleta === null || atleta === undefined) {
    return 'Atleta: —';
  }

  if (typeof atleta === 'string') {
    const nombre = texto(atleta);
    return nombre ? `Atleta: ${nombre}` : 'Atleta: —';
  }

  const nombre = [
    texto(atleta.nombreAtleta) || texto(atleta.nombre),
    texto(atleta.apellidosAtleta) || texto(atleta.apellidos),
  ].filter(Boolean).join(' ');
  const ci = texto(atleta.ciAtleta) || texto(atleta.numId) || texto(atleta.idAtleta);

  if (!nombre && !ci) return 'Atleta: —';
  return `Atleta: ${nombre}${ci ? ` (${ci})` : ''}`;
};

export const etiquetaPrueba = (prueba) => {
  if (prueba === null || prueba === undefined) {
    return 'Prueba: —';
  }

  if (typeof prueba === 'string') {
    const nombre = texto(prueba);
    return nombre ? `Prueba: ${nombre}` : 'Prueba: —';
  }

  const nombre = texto(prueba.nombrePrueba) || texto(prueba.nombre);
  const unidad = texto(prueba.unidadMedida);

  if (!nombre) return 'Prueba: —';
  return `Prueba: ${nombre}${unidad ? ` (${unidad})` : ''}`;
};
