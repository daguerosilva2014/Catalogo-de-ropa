import '@fontsource-variable/bricolage-grotesque';
import '@fontsource-variable/instrument-sans';
import { Link, Outlet } from 'react-router';
import { CarritoProvider, useCarrito } from '../funcionalidades/carrito/CarritoContext.jsx';
import logo from './logo-indu-aguero.png';

/**
 * Estructura común de las páginas públicas: encabezado con el nombre de la tienda y el carrito. La clase
 * "publico" aplica la identidad de la tienda (colores y tipografías) sin cambiar el panel de administración.
 */
export function DisenioPublico() {
  return (
    <CarritoProvider>
      <div className="publico">
        <header className="publico-encabezado">
          <div className="publico-encabezado-contenido">
            <Link to="/" className="marca">
              {/* alt vacío: el nombre de la tienda ya está escrito al lado, dentro del mismo enlace. */}
              <img src={logo} alt="" width="36" height="36" />
              <span>Indu Aguero</span>
            </Link>
            <EnlaceCarrito />
          </div>
        </header>
        <Outlet />
      </div>
    </CarritoProvider>
  );
}

function EnlaceCarrito() {
  const { unidades } = useCarrito();
  return (
    <Link to="/carrito" className="enlace-carrito" aria-label={`Carrito (${unidades})`}>
      <IconoBolsa />
      <span className="enlace-carrito-texto">Carrito</span>
      {/* key: al cambiar la cantidad, el contador se vuelve a crear y repite su pequeña animación. */}
      {unidades > 0 && <span key={unidades} className="enlace-carrito-contador">{unidades}</span>}
    </Link>
  );
}

function IconoBolsa() {
  return (
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" focusable="false">
      <path d="M5 8h14l-1 12H6L5 8z" />
      <path d="M9 8V6a3 3 0 0 1 6 0v2" />
    </svg>
  );
}
