import { Link, Outlet } from 'react-router';
import { CarritoProvider, useCarrito } from '../funcionalidades/carrito/CarritoContext.jsx';

/** Estructura común de las páginas públicas: encabezado con el nombre de la tienda y el enlace al carrito. */
export function DisenioPublico() {
  return (
    <CarritoProvider>
      <header className="publico-encabezado">
        <div className="publico-encabezado-contenido">
          <Link to="/" className="publico-titulo">Catálogo de ropa</Link>
          <EnlaceCarrito />
        </div>
      </header>
      <Outlet />
    </CarritoProvider>
  );
}

function EnlaceCarrito() {
  const { unidades } = useCarrito();
  return <Link to="/carrito">Carrito ({unidades})</Link>;
}
