import { get, post } from '../../servicios/api.js';

export function registrarIngreso(varianteId, cantidad) {
  return post(`/api/admin/variantes/${varianteId}/ingresos`, { cantidad });
}

export function registrarAjuste(varianteId, cantidadFinal, motivo) {
  return post(`/api/admin/variantes/${varianteId}/ajustes`, { cantidadFinal, motivo });
}

export function obtenerHistorial(productoId, pagina) {
  return get(`/api/admin/productos/${productoId}/movimientos?pagina=${pagina}`);
}
