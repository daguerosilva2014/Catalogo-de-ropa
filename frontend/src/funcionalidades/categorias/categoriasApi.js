import { eliminar, get, post, put } from '../../servicios/api.js';

const RUTA = '/api/admin/categorias';

export function listarCategorias() {
  return get(RUTA);
}

export function crearCategoria(nombre) {
  return post(RUTA, { nombre });
}

export function renombrarCategoria(id, nombre) {
  return put(`${RUTA}/${id}`, { nombre });
}

export function eliminarCategoria(id) {
  return eliminar(`${RUTA}/${id}`);
}
