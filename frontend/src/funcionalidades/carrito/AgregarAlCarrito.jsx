import { useState } from 'react';
import { Link } from 'react-router';
import { MAXIMO_POR_VARIANTE, useCarrito } from './CarritoContext.jsx';

/** Botón del detalle que suma una unidad de la variante elegida (undefined si todavía no hay talle). */
export function AgregarAlCarrito({ producto, color, fotoUrl, variante }) {
  const { agregar, cantidadDe } = useCarrito();
  const [agregada, setAgregada] = useState(null);

  const enCarrito = variante ? cantidadDe(variante.id) : 0;
  const alcanzoMaximo = enCarrito >= MAXIMO_POR_VARIANTE;

  function alAgregar() {
    agregar({
      varianteId: variante.id,
      productoId: producto.id,
      nombre: producto.nombre,
      talle: variante.talle,
      color,
      precio: producto.precio,
      fotoUrl,
    });
    setAgregada(variante.id);
  }

  return (
    <div className="agregar-carrito">
      <button type="button" disabled={!variante || alcanzoMaximo} onClick={alAgregar}>
        Agregar al carrito
      </button>
      {!variante && <p className="ayuda">Elegí un talle disponible para agregarlo.</p>}
      {alcanzoMaximo && (
        <p className="ayuda">Ya tenés {MAXIMO_POR_VARIANTE} unidades, el máximo por talle y color.</p>
      )}
      {/* El aviso se muestra solo para la variante recién agregada; cambia si se elige otro talle o color. */}
      {variante && agregada === variante.id && (
        <p role="status" className="confirmacion">
          Agregado. Tenés {enCarrito} en el carrito. <Link to="/carrito">Ver carrito</Link>
        </p>
      )}
    </div>
  );
}
