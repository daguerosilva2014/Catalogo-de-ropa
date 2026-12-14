import { useState } from 'react';
import { Link } from 'react-router';
import { MAXIMO_POR_VARIANTE, useCarrito } from './CarritoContext.jsx';
import { FormularioConsulta } from './FormularioConsulta.jsx';
import { formatearPrecio } from '../productos/formato.js';

const CANTIDADES = Array.from({ length: MAXIMO_POR_VARIANTE }, (_, i) => i + 1);

/** Prendas elegidas con su cantidad, subtotal y el total estimado, y el formulario de consulta. */
export function PantallaCarrito() {
  const { items, total, cambiarCantidad, actualizarPrecio, quitar } = useCarrito();
  // Problemas que informó la última consulta: [{ varianteId, tipo, mensaje, precioActual }].
  const [problemas, setProblemas] = useState([]);

  function recibirProblemas(nuevos) {
    setProblemas(nuevos);
    // El carrito pasa a tener el precio vigente; el aviso queda visible para que el cliente lo revise.
    for (const problema of nuevos) {
      if (problema.tipo === 'PRECIO_CAMBIADO') actualizarPrecio(problema.varianteId, problema.precioActual);
    }
  }

  // Al ajustar o quitar un ítem, sus avisos dejan de aplicar; la próxima consulta lo verifica de nuevo.
  function descartarProblemas(varianteId) {
    setProblemas((actuales) => actuales.filter((p) => p.varianteId !== varianteId));
  }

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
    <main className="carrito-pagina">
      <h1>Carrito</h1>
      <ul className="carrito" aria-label="Prendas en el carrito">
        {items.map((item) => {
          const avisos = problemas.filter((p) => p.varianteId === item.varianteId);
          const descripcion = `${item.nombre}, talle ${item.talle}, color ${item.color}`;
          return (
            <li key={item.varianteId}
              className={avisos.length > 0 ? 'carrito-item carrito-item-con-avisos' : 'carrito-item'}>
              {/* alt vacío: el nombre de la prenda ya está en el enlace. */}
              {item.fotoUrl
                ? <img src={item.fotoUrl} alt="" />
                : <span className="sin-foto" aria-hidden="true">Sin foto</span>}
              <div className="carrito-datos">
                <Link to={`/productos/${item.productoId}`}>{item.nombre}</Link>
                <span>Talle {item.talle} · Color {item.color}</span>
                <span>{formatearPrecio(item.precio)} c/u</span>
              </div>
              <div className="carrito-acciones">
                <label htmlFor={`cantidad-${item.varianteId}`}>Cantidad</label>
                <select id={`cantidad-${item.varianteId}`} value={item.cantidad}
                  onChange={(e) => {
                    cambiarCantidad(item.varianteId, Number(e.target.value));
                    descartarProblemas(item.varianteId);
                  }}>
                  {CANTIDADES.map((n) => <option key={n} value={n}>{n}</option>)}
                </select>
                <span>Subtotal: {formatearPrecio(item.precio * item.cantidad)}</span>
                <button type="button" className="secundario" aria-label={`Quitar ${descripcion}`}
                  onClick={() => {
                    quitar(item.varianteId);
                    descartarProblemas(item.varianteId);
                  }}>
                  Quitar
                </button>
              </div>
              {avisos.length > 0 && (
                <ul className="carrito-avisos" aria-label={`Avisos de ${descripcion}`}>
                  {avisos.map((aviso) => <li key={aviso.tipo}>{aviso.mensaje}</li>)}
                </ul>
              )}
            </li>
          );
        })}
      </ul>
      <div className="carrito-cierre">
        <div className="carrito-resumen">
          <p className="carrito-total">Total estimado: {formatearPrecio(total)}</p>
          <p className="ayuda">El carrito no reserva prendas: la disponibilidad y el precio se confirman al consultar.</p>
        </div>
        <FormularioConsulta onProblemas={recibirProblemas} />
      </div>
    </main>
  );
}
