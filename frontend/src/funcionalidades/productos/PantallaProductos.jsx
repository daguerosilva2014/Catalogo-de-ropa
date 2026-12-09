import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { listarProductos } from './productosApi.js';
import { formatearPrecio, NOMBRES_ESTADO } from './formato.js';

export function PantallaProductos() {
  const [productos, setProductos] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    listarProductos().then(setProductos).catch((e) => setError(e.message));
  }, []);

  return (
    <main>
      <div className="encabezado-pantalla">
        <h1>Prendas</h1>
        <Link to="/admin/productos/nueva" className="boton">Nueva prenda</Link>
      </div>

      {error && <p role="alert">{error}</p>}
      {!error && productos === null && <p role="status">Cargando…</p>}
      {productos?.length === 0 && <p>Todavía no hay prendas. Creá la primera con «Nueva prenda».</p>}
      {productos?.length > 0 && (
        <ul className="lista">
          {productos.map((producto) => (
            <li key={producto.id} className="fila">
              <Link to={`/admin/productos/${producto.id}`} className="fila-texto">{producto.nombre}</Link>
              <span className="dato-secundario">{producto.categoria?.nombre ?? 'Sin categoría'}</span>
              <span className="dato-secundario">{formatearPrecio(producto.precio)}</span>
              <span className={`etiqueta etiqueta-${producto.estado.toLowerCase()}`}>
                {NOMBRES_ESTADO[producto.estado]}
              </span>
            </li>
          ))}
        </ul>
      )}
    </main>
  );
}
