import { get, post } from '../../servicios/api.js';

const RUTA = '/api/admin/ventas';

export const NOMBRES_CANAL = {
  WHATSAPP: 'WhatsApp',
  INSTAGRAM: 'Instagram',
  PRESENCIAL: 'Presencial',
  OTRO: 'Otro',
};

export function registrarVenta({ compradorNombre, compradorTelefono, canal, items }) {
  return post(RUTA, { compradorNombre, compradorTelefono, canal, items });
}

export function obtenerVenta(id) {
  return get(`${RUTA}/${id}`);
}
