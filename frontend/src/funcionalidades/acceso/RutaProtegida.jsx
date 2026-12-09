import { Navigate, useLocation } from 'react-router';
import { useSesion } from './SesionContext.jsx';

/**
 * Muestra su contenido solo con la sesión iniciada; si no, lleva a la pantalla de acceso y recuerda
 * a dónde se quería ir. Es una ayuda de navegación: la protección real la hace el backend.
 */
export function RutaProtegida({ children }) {
  const { estado } = useSesion();
  const ubicacion = useLocation();

  if (estado === 'cargando') {
    return <p role="status">Cargando…</p>;
  }
  if (estado === 'anonimo') {
    return <Navigate to="/admin/login" replace state={{ desde: ubicacion.pathname }} />;
  }
  return children;
}
