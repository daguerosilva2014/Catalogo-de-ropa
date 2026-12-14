import { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router';
import { obtenerProductoPublico } from './catalogoApi.js';
import { formatearPrecio } from '../productos/formato.js';
import { AgregarAlCarrito } from '../carrito/AgregarAlCarrito.jsx';

/** Detalle público de una prenda: fotos del color elegido y los talles de ese color con su disponibilidad. */
export function PantallaProductoPublico() {
  const { id } = useParams();
  const [producto, setProducto] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let vigente = true;
    setProducto(null);
    setError(null);
    obtenerProductoPublico(id)
      .then((datos) => vigente && setProducto(datos))
      .catch((e) => vigente && setError(e.status === 404
        ? 'Esta prenda no existe o ya no está disponible.'
        : e.message));
    return () => { vigente = false; };
  }, [id]);

  return (
    <main className="detalle">
      <p className="volver"><Link to="/">← Volver al catálogo</Link></p>
      {error && <p role="alert">{error}</p>}
      {!error && producto === null && <p role="status">Cargando…</p>}
      {/* key: al pasar a otra prenda, la selección de color y talle empieza de nuevo. */}
      {producto && <DetalleProducto key={producto.id} producto={producto} />}
    </main>
  );
}

function DetalleProducto({ producto }) {
  // Los colores en el orden en que llegan las variantes (el backend las ordena por color y talle).
  const colores = [...new Set(producto.variantes.map((v) => v.color))];
  // Se empieza por el primer color con algún talle disponible, para no abrir mostrando todo agotado.
  const colorInicial = producto.variantes.find((v) => v.disponible)?.color ?? colores[0];
  const [color, setColor] = useState(colorInicial);
  const [talle, setTalle] = useState(null);

  const variantesDelColor = producto.variantes.filter((v) => v.color === color);
  const fotosDelColor = producto.fotos.filter((f) => f.color === color);

  function elegirColor(nuevoColor) {
    setColor(nuevoColor);
    // El talle elegido se conserva solo si también está disponible en el color nuevo.
    const sigueDisponible = producto.variantes
      .some((v) => v.color === nuevoColor && v.talle === talle && v.disponible);
    if (!sigueDisponible) setTalle(null);
  }

  return (
    <div className="detalle-producto">
      {/* key: al cambiar de color, la galería vuelve a la primera foto. */}
      <GaleriaColor key={color} nombre={producto.nombre} color={color} fotos={fotosDelColor} />

      <div className="detalle-informacion">
        <p className="detalle-categoria">{producto.categoria.nombre}</p>
        <h1 className="detalle-nombre">{producto.nombre}</h1>
        <p className="detalle-precio">{formatearPrecio(producto.precio)}</p>
        {producto.sinStock && <p className="etiqueta-agotado">Sin stock</p>}

        <fieldset className="opciones">
          <legend>Color</legend>
          {colores.map((c) => (
            <label key={c} className="opcion">
              <input type="radio" name="color" value={c} checked={c === color} className="opcion-radio"
                onChange={() => elegirColor(c)} />
              <span>{c}</span>
            </label>
          ))}
        </fieldset>

        <fieldset className="opciones">
          <legend>Talle</legend>
          {variantesDelColor.map((v) => (
            // La disponibilidad se indica con texto y deshabilitando la opción, no solo con color.
            <label key={v.id} className="opcion opcion-talle">
              <input type="radio" name="talle" value={v.talle} checked={v.talle === talle} className="opcion-radio"
                disabled={!v.disponible} onChange={() => setTalle(v.talle)}
                aria-label={v.disponible ? undefined : `${v.talle} (sin stock)`} />
              <span className="opcion-talle-letra">{v.talle}</span>
              {!v.disponible && <span className="opcion-nota" aria-hidden="true">sin stock</span>}
            </label>
          ))}
        </fieldset>

        <AgregarAlCarrito producto={producto} color={color} fotoUrl={fotosDelColor[0]?.url ?? null}
          variante={variantesDelColor.find((v) => v.talle === talle && v.disponible)} />

        {producto.descripcion && <p className="detalle-descripcion">{producto.descripcion}</p>}
      </div>
    </div>
  );
}

/**
 * Fotos del color elegido en una tira que se desliza con el dedo (scroll-snap de CSS), con miniaturas para
 * saltar a una foto. Desplazar la tira actualiza la miniatura marcada.
 */
function GaleriaColor({ nombre, color, fotos }) {
  const pista = useRef(null);
  const [actual, setActual] = useState(0);

  if (fotos.length === 0) {
    return <div className="galeria-producto"><span className="sin-foto">Sin foto</span></div>;
  }

  function alDesplazar() {
    const elemento = pista.current;
    setActual(Math.round(elemento.scrollLeft / elemento.clientWidth));
  }

  function mostrarFoto(indice) {
    const elemento = pista.current;
    const sinAnimacion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    elemento.scrollTo?.({ left: indice * elemento.clientWidth, behavior: sinAnimacion ? 'auto' : 'smooth' });
    setActual(indice);
  }

  return (
    <div className="galeria-producto">
      {/* tabIndex: una zona que se desplaza tiene que poder recorrerse con el teclado (flechas). */}
      <ul className="galeria-pista" ref={pista} onScroll={alDesplazar} tabIndex={0}
        aria-label={`Fotos en color ${color}`}>
        {fotos.map((foto, i) => (
          <li key={foto.url}>
            <img src={foto.url} alt={`${nombre}, color ${color}, foto ${i + 1} de ${fotos.length}`} />
          </li>
        ))}
      </ul>
      {fotos.length > 1 && (
        <div className="galeria-miniaturas">
          {fotos.map((foto, i) => (
            <button key={foto.url} type="button" className="galeria-miniatura" onClick={() => mostrarFoto(i)}
              aria-label={`Ver foto ${i + 1} de ${fotos.length}`} aria-current={i === actual}>
              <img src={foto.url} alt="" />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
