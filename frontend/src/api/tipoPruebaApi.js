const API_URL = '/api/tipos-prueba';

export const MENSAJE_RED = 'No se pudo conectar con el servidor.';

const solicitar = async (url, opciones) => {
  try {
    return opciones === undefined ? await fetch(url) : await fetch(url, opciones);
  } catch (error) {
    if (error?.name === 'AbortError') throw error;
    throw new Error(MENSAJE_RED, { cause: error });
  }
};

const manejarRespuesta = async (res) => {
  if (!res.ok) {
    let mensajeError = 'Ocurrió un error inesperado en el servidor.';
    try {
      const errorData = await res.json();
      mensajeError = errorData.mensaje || errorData.message || mensajeError;
    } catch {
      try {
        const texto = await res.text();
        mensajeError = texto.substring(0, 100);
      } catch {
        // Si todo falla, dejamos el mensaje por defecto
      }
    }
    throw Object.assign(new Error(mensajeError), { status: res.status });
  }
  return res;
};

export const obtenerTiposPrueba = async ({ signal } = {}) => {
  const res =
    signal === undefined
      ? await solicitar(API_URL)
      : await solicitar(API_URL, { signal });
  await manejarRespuesta(res);
  return res.json();
};
