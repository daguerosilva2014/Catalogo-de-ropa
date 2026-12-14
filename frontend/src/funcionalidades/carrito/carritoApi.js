import { post } from '../../servicios/api.js';

/** Verifica el carrito en el servidor y devuelve { urlWhatsapp }. Ante cambios responde 409 con los problemas. */
export function solicitarConsulta(nombre, telefono, items) {
  return post('/api/catalogo/consultas', {
    nombre,
    telefono,
    items: items.map((i) => ({ varianteId: i.varianteId, cantidad: i.cantidad, precioMostrado: i.precio })),
  });
}

// Se navega en la misma pestaña: en los celulares, abrir una ventana nueva después de esperar la respuesta del
// servidor suele bloquearse. Está aparte para poder reemplazarla en las pruebas.
export function abrirWhatsapp(url) {
  window.location.assign(url);
}
