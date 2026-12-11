import { useEffect, useState } from 'react';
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
    <main>
      <p><Link to="/">← Volver al catálogo</Link></p>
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
      <GaleriaColor nombre={producto.nombre} color={color} fotos={fotosDelColor} />

      <div className="detalle-informacion">
        <p className="detalle-categoria">{producto.categoria.nombre}</p>
        <h1>{producto.nombre}</h1>
        <p className="detalle-precio">{formatearPrecio(producto.precio)}</p>
        {producto.sinStock && <p className="etiqueta">Sin stock</p>}
        {producto.descripcion && <p>{producto.descripcion}</p>}

        <fieldset className="opciones">
          <legend>Color</legend>
          {colores.map((c) => (
            <label key={c} className="opcion">
              <input type="radio" name="color" value={c} checked={c === color}
                onChange={() => elegirColor(c)} />
              <span>{c}</span>
            </label>
          ))}
        </fieldset>

        <fieldset className="opciones">
          <legend>Talle</legend>
          {variantesDelColor.map((v) => (
            // La disponibilidad se indica con texto y deshabilitando la opción, no solo con color.
            <label key={v.id} className="opcion">
              <input type="radio" name="talle" value={v.talle} checked={v.talle === talle}
                disabled={!v.disponible} onChange={() => setTalle(v.talle)} />
              <span>{v.disponible ? v.talle : `${v.talle} (sin stock)`}</span>
            </label>
          ))}
        </fieldset>

        <AgregarAlCarrito producto={producto} color={color} fotoUrl={fotosDelColor[0]?.url ?? null}
          variante={variantesDelColor.find((v) => v.talle === talle && v.disponible)} />
      </div>
    </div>
  );
}

function GaleriaColor({ nombre, color, fotos }) {
  if (fotos.length === 0) {
    return <div className="detalle-fotos"><span className="tarjeta-sin-foto">Sin foto</span></div>;
  }
  return (
    <ul className="detalle-fotos" aria-label={`Fotos en color ${color}`}>
      {fotos.map((foto, i) => (
        <li key={foto.url}>
          <img src={foto.url} alt={`${nombre}, color ${color}, foto ${i + 1} de ${fotos.length}`} />
        </li>
      ))}
    </ul>
  );
}
