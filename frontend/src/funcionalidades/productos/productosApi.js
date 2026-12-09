import { eliminar, get, post, put } from '../../servicios/api.js';

const RUTA = '/api/admin/productos';

export function listarProductos() {
  return get(RUTA);
}

export function obtenerProducto(id) {
  return get(`${RUTA}/${id}`);
}

export function crearProducto(datos) {
  return post(RUTA, datos);
}

export function modificarProducto(id, datos) {
  return put(`${RUTA}/${id}`, datos);
}

export function publicarProducto(id) {
  return post(`${RUTA}/${id}/publicar`);
}

export function despublicarProducto(id) {
  return post(`${RUTA}/${id}/despublicar`);
}

export function crearVariante(productoId, { talle, color, stockInicial }) {
  return post(`${RUTA}/${productoId}/variantes`, { talle, color, stockInicial });
}

export function eliminarVariante(varianteId) {
  return eliminar(`/api/admin/variantes/${varianteId}`);
}

export function renombrarColor(productoId, actual, nuevo) {
  return post(`${RUTA}/${productoId}/colores/renombrar`, { actual, nuevo });
}

export function cargarFoto(productoId, color, archivo) {
  const datos = new FormData();
  datos.append('color', color);
  datos.append('archivo', archivo);
  return post(`${RUTA}/${productoId}/fotos`, datos);
}

export function eliminarFoto(fotoId) {
  return eliminar(`/api/admin/fotos/${fotoId}`);
}
