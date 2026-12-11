import { Link } from 'react-router';
import { MAXIMO_POR_VARIANTE, useCarrito } from './CarritoContext.jsx';
import { formatearPrecio } from '../productos/formato.js';

const CANTIDADES = Array.from({ length: MAXIMO_POR_VARIANTE }, (_, i) => i + 1);

/** Prendas elegidas con su cantidad, subtotal y el total estimado. */
export function PantallaCarrito() {
  const { items, total, cambiarCantidad, quitar } = useCarrito();

  if (items.length === 0) {
    return (
      <main>
        <h1>Carrito</h1>
        <p>Tu carrito está vacío.</p>
        <p><Link to="/">Ver el catálogo</Link></p>
      </main>
    );
  }

  return (
    <main>
      <h1>Carrito</h1>
      <ul className="carrito" aria-label="Prendas en el carrito">
        {items.map((item) => (
          <li key={item.varianteId} className="carrito-item">
            {/* alt vacío: el nombre de la prenda ya está en el enlace. */}
            {item.fotoUrl
              ? <img src={item.fotoUrl} alt="" />
              : <span className="tarjeta-sin-foto" aria-hidden="true">Sin foto</span>}
            <div className="carrito-datos">
              <Link to={`/productos/${item.productoId}`}>{item.nombre}</Link>
              <span>Talle {item.talle} · Color {item.color}</span>
              <span>{formatearPrecio(item.precio)} c/u</span>
            </div>
            <div className="carrito-acciones">
              <label htmlFor={`cantidad-${item.varianteId}`}>Cantidad</label>
              <select id={`cantidad-${item.varianteId}`} value={item.cantidad}
                onChange={(e) => cambiarCantidad(item.varianteId, Number(e.target.value))}>
                {CANTIDADES.map((n) => <option key={n} value={n}>{n}</option>)}
              </select>
              <span>Subtotal: {formatearPrecio(item.precio * item.cantidad)}</span>
              <button type="button" className="secundario" onClick={() => quitar(item.varianteId)}
                aria-label={`Quitar ${item.nombre}, talle ${item.talle}, color ${item.color}`}>
                Quitar
              </button>
            </div>
          </li>
        ))}
      </ul>
      <p className="carrito-total">Total estimado: {formatearPrecio(total)}</p>
      <p className="ayuda">El carrito no reserva prendas: la disponibilidad y el precio se confirman al consultar.</p>
    </main>
  );
}
