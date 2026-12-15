import { eliminar, get, put } from '../../servicios/api.js';

const RUTA = '/api/admin/mensajes/consulta-compra';

export function obtenerMensajeConsulta() {
  return get(RUTA);
}

export function guardarMensajeConsulta(texto) {
  return put(RUTA, { texto });
}

export function restaurarMensajeConsulta() {
  return eliminar(RUTA);
}
