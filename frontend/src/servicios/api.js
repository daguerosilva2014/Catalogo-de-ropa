// Comunicación con el backend: envía y recibe JSON (o un FormData con archivos), agrega el token CSRF
// y convierte los errores (ProblemDetail, RFC 9457) en un ErrorApi con un mensaje que se puede mostrar.

const COOKIE_CSRF = 'XSRF-TOKEN';

export class ErrorApi extends Error {
  constructor(status, mensaje, { errores = [], campos = {}, problemas = [] } = {}) {
    super(mensaje);
    this.name = 'ErrorApi';
    // 0 significa que no hubo respuesta del servidor.
    this.status = status;
    // Lista de problemas generales (por ejemplo, requisitos de contraseña que faltan).
    this.errores = errores;
    // Mensaje de cada campo inválido: { nombre: 'Completá este dato.' }.
    this.campos = campos;
    // Problemas de elementos puntuales (por ejemplo, prendas del carrito que cambiaron al consultar).
    this.problemas = problemas;
  }
}

export function get(ruta) {
  return solicitar(ruta, 'GET');
}

export function post(ruta, cuerpo) {
  return solicitar(ruta, 'POST', cuerpo);
}

export function put(ruta, cuerpo) {
  return solicitar(ruta, 'PUT', cuerpo);
}

// "delete" es una palabra reservada de JavaScript, por eso se llama "eliminar".
export function eliminar(ruta) {
  return solicitar(ruta, 'DELETE');
}

async function solicitar(ruta, metodo, cuerpo) {
  const headers = { Accept: 'application/json' };
  // Con un FormData no se indica el Content-Type: el navegador lo arma con el separador de las partes.
  const esFormulario = cuerpo instanceof FormData;
  if (cuerpo !== undefined && !esFormulario) {
    headers['Content-Type'] = 'application/json';
  }
  if (metodo !== 'GET') {
    headers['X-XSRF-TOKEN'] = await obtenerTokenCsrf();
  }

  let respuesta;
  try {
    respuesta = await fetch(ruta, {
      method: metodo,
      headers,
      body: cuerpo === undefined || esFormulario ? cuerpo : JSON.stringify(cuerpo),
    });
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor.');
  }

  const datos = await leerJson(respuesta);
  if (!respuesta.ok) {
    throw new ErrorApi(
      respuesta.status,
      datos?.detail ?? 'Ocurrió un error inesperado. Volvé a intentarlo.',
      { errores: datos?.errores ?? [], campos: datos?.campos ?? {}, problemas: datos?.problemas ?? [] },
    );
  }
  return datos;
}

// El backend entrega el token en la cookie XSRF-TOKEN al consultar la sesión. Iniciar o cerrar sesión
// borra esa cookie, así que si falta se pide una nueva antes de enviar la solicitud.
async function obtenerTokenCsrf() {
  let token = leerCookie(COOKIE_CSRF);
  if (!token) {
    try {
      await fetch('/api/acceso/sesion', { headers: { Accept: 'application/json' } });
    } catch {
      // Si el servidor no responde, la solicitud principal fallará e informará el error.
    }
    token = leerCookie(COOKIE_CSRF);
  }
  return token ?? '';
}

function leerCookie(nombre) {
  const prefijo = `${nombre}=`;
  const cookie = document.cookie.split('; ').find((c) => c.startsWith(prefijo));
  return cookie ? decodeURIComponent(cookie.slice(prefijo.length)) : null;
}

async function leerJson(respuesta) {
  // Los errores llegan como application/problem+json; las respuestas 204 no tienen cuerpo.
  if (!respuesta.headers.get('Content-Type')?.includes('json')) {
    return null;
  }
  try {
    return await respuesta.json();
  } catch {
    return null;
  }
}
