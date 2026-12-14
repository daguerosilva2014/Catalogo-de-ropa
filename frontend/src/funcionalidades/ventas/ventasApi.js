import { get, post } from '../../servicios/api.js';

const RUTA = '/api/admin/ventas';

export const NOMBRES_CANAL = {
  WHATSAPP: 'WhatsApp',
  INSTAGRAM: 'Instagram',
  PRESENCIAL: 'Presencial',
  OTRO: 'Otro',
};

export function listarVentas(buscar, pagina) {
  const parametros = new URLSearchParams({ pagina: String(pagina) });
  if (buscar) parametros.set('buscar', buscar);
  return get(`${RUTA}?${parametros}`);
}

export function registrarVenta({ compradorNombre, compradorTelefono, canal, items }) {
  return post(RUTA, { compradorNombre, compradorTelefono, canal, items });
}

export function obtenerVenta(id) {
  return get(`${RUTA}/${id}`);
}

export function registrarDevolucion(ventaId, { motivo, items }) {
  return post(`${RUTA}/${ventaId}/devoluciones`, { motivo, items });
}

export function anularVenta(ventaId, items) {
  return post(`${RUTA}/${ventaId}/anulacion`, { items });
}
