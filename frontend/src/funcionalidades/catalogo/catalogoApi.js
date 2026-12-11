import { get } from '../../servicios/api.js';

const RUTA = '/api/catalogo';

/** Los filtros que entiende el backend. Los mismos nombres se usan en la URL de la pantalla. */
export const FILTROS = ['categoria', 'precioMin', 'precioMax', 'talle'];

export function listarCategoriasPublicas() {
  return get(`${RUTA}/categorias`);
}

/** filtros: { categoria, precioMin, precioMax, talle }; los vacíos no se envían. */
export function listarProductosPublicos(filtros) {
  const parametros = new URLSearchParams();
  for (const nombre of FILTROS) {
    if (filtros[nombre]) parametros.set(nombre, filtros[nombre]);
  }
  const consulta = parametros.toString();
  return get(`${RUTA}/productos${consulta ? `?${consulta}` : ''}`);
}

export function obtenerProductoPublico(id) {
  return get(`${RUTA}/productos/${id}`);
}
