import { useEffect, useState } from 'react';
import { listarProductos, obtenerProducto } from '../productos/productosApi.js';

/**
 * Elige una prenda, después su talle y color, y la cantidad. Muestra el stock de cada variante como ayuda;
 * el backend vuelve a comprobarlo al confirmar la venta.
 * onAgregar recibe { varianteId, prenda, talle, color, precio, stock } y la cantidad.
 */
export function SelectorVariante({ onAgregar }) {
  const [productos, setProductos] = useState([]);
  const [productoId, setProductoId] = useState('');
  const [producto, setProducto] = useState(null);
  const [varianteId, setVarianteId] = useState('');
  const [cantidad, setCantidad] = useState('1');
  const [error, setError] = useState(null);

  useEffect(() => {
    listarProductos()
      .then(setProductos)
      .catch((e) => setError(`No se pudieron cargar las prendas: ${e.message}`));
  }, []);

  useEffect(() => {
    setProducto(null);
    setVarianteId('');
    if (productoId === '') return undefined;
    let vigente = true;
    obtenerProducto(productoId)
      .then((detalle) => {
        if (vigente) setProducto(detalle);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [productoId]);

  function agregar(evento) {
    evento.preventDefault();
    const variante = producto.variantes.find((v) => v.id === Number(varianteId));
    onAgregar({
      varianteId: variante.id,
      prenda: producto.nombre,
      talle: variante.talle,
      color: variante.color,
      precio: producto.precio,
      stock: variante.stock,
    }, Number(cantidad));
    setVarianteId('');
    setCantidad('1');
  }

  return (
    <form onSubmit={agregar} className="formulario-en-linea" aria-label="Agregar prenda a la venta">
      <div>
        <label htmlFor="selector-prenda">Prenda</label>
        <select id="selector-prenda" value={productoId} onChange={(e) => setProductoId(e.target.value)}>
          <option value="">Elegí una prenda</option>
          {productos.map((p) => <option key={p.id} value={p.id}>{p.nombre}</option>)}
        </select>
      </div>
      <div>
        <label htmlFor="selector-variante">Color y talle</label>
        <select id="selector-variante" value={varianteId} required disabled={!producto}
          onChange={(e) => setVarianteId(e.target.value)}>
          <option value="">Elegí color y talle</option>
          {producto?.variantes.map((v) => (
            <option key={v.id} value={v.id} disabled={v.stock === 0}>
              {v.color} {v.talle} ({v.stock === 0 ? 'sin stock' : `${v.stock} disponibles`})
            </option>
          ))}
        </select>
      </div>
      <div>
        <label htmlFor="selector-cantidad">Cantidad</label>
        <input id="selector-cantidad" type="number" min="1" max="100000" step="1" required value={cantidad}
          onChange={(e) => setCantidad(e.target.value)} />
      </div>
      <button type="submit" className="secundario" disabled={varianteId === ''}>Agregar</button>
      {error && <p role="alert">{error}</p>}
    </form>
  );
}
