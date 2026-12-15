import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router';
import { useSesion } from '../funcionalidades/acceso/SesionContext.jsx';

/** Estructura común de las pantallas del panel: encabezado con menú, usuario y cierre de sesión. */
export function DisenioPanel() {
  const { correo, cerrarSesion } = useSesion();
  const navigate = useNavigate();
  const [cerrando, setCerrando] = useState(false);
  const [error, setError] = useState(null);

  async function salir() {
    setCerrando(true);
    setError(null);
    try {
      await cerrarSesion();
      navigate('/admin/login', { replace: true });
    } catch (e) {
      setError(e.message);
      setCerrando(false);
    }
  }

  return (
    <>
      <header className="panel-encabezado">
        <div className="panel-encabezado-contenido">
          <span className="panel-titulo">Panel</span>
          <nav className="panel-menu" aria-label="Secciones del panel">
            {/* end: "Inicio" solo se marca como actual en /admin, no en sus subrutas. */}
            <NavLink to="/admin" end>Inicio</NavLink>
            <NavLink to="/admin/productos">Prendas</NavLink>
            <NavLink to="/admin/categorias">Categorías</NavLink>
            <NavLink to="/admin/ventas">Ventas</NavLink>
            <NavLink to="/admin/mensajes">Mensajes</NavLink>
          </nav>
          <div className="panel-usuario">
            <span>Sesión iniciada como {correo}.</span>
            <button type="button" className="secundario" onClick={salir} disabled={cerrando}>
              {cerrando ? 'Cerrando sesión…' : 'Cerrar sesión'}
            </button>
          </div>
        </div>
      </header>
      {error && <p role="alert">{error}</p>}
      <Outlet />
    </>
  );
}
