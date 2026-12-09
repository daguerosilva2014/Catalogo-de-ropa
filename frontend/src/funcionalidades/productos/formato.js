const PESOS = new Intl.NumberFormat('es-AR', { style: 'currency', currency: 'ARS' });

/** 19999.9 → "$ 19.999,90". Un precio que falta (borrador) se muestra como "Sin precio". */
export function formatearPrecio(precio) {
  return precio == null ? 'Sin precio' : PESOS.format(precio);
}

export const NOMBRES_ESTADO = {
  BORRADOR: 'Borrador',
  PUBLICADO: 'Publicada',
  DESPUBLICADO: 'Despublicada',
};
