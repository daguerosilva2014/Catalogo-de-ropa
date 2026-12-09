import { BrowserRouter, Outlet, Route, Routes } from 'react-router';
import { EstadoServidor } from './EstadoServidor.jsx';
import { SesionProvider } from '../funcionalidades/acceso/SesionContext.jsx';
import { RutaProtegida } from '../funcionalidades/acceso/RutaProtegida.jsx';
import { PantallaLogin } from '../funcionalidades/acceso/PantallaLogin.jsx';
import { PanelInicio } from '../funcionalidades/acceso/PanelInicio.jsx';
import { DisenioPanel } from '../panel/DisenioPanel.jsx';
import { PantallaCategorias } from '../funcionalidades/categorias/PantallaCategorias.jsx';
import { PantallaProductos } from '../funcionalidades/productos/PantallaProductos.jsx';
import { PantallaNuevoProducto } from '../funcionalidades/productos/PantallaNuevoProducto.jsx';
import { PantallaProducto } from '../funcionalidades/productos/PantallaProducto.jsx';
import { PantallaSolicitarRecuperacion } from '../funcionalidades/acceso/PantallaSolicitarRecuperacion.jsx';
import { PantallaNuevaContrasena } from '../funcionalidades/acceso/PantallaNuevaContrasena.jsx';

export function App() {
  return (
    <BrowserRouter>
      <Rutas />
    </BrowserRouter>
  );
}

// Separadas del router para que las pruebas puedan usarlas con un MemoryRouter.
export function Rutas() {
  return (
    <Routes>
      <Route path="/" element={<EstadoServidor />} />
      {/* La sesión solo se consulta en las páginas del panel, no en las públicas. */}
      <Route path="/admin" element={<SesionProvider><Outlet /></SesionProvider>}>
        <Route path="login" element={<PantallaLogin />} />
        {/* Todas las pantallas privadas comparten el encabezado del panel. */}
        <Route element={<RutaProtegida><DisenioPanel /></RutaProtegida>}>
          <Route index element={<PanelInicio />} />
          <Route path="categorias" element={<PantallaCategorias />} />
          <Route path="productos" element={<PantallaProductos />} />
          <Route path="productos/nueva" element={<PantallaNuevoProducto />} />
          <Route path="productos/:id" element={<PantallaProducto />} />
        </Route>
      </Route>
      {/* Fuera de SesionProvider: no necesitan sesión, y al volver al acceso la sesión se consulta de nuevo
          (cambiar la contraseña cierra las sesiones abiertas). */}
      <Route path="/admin/recuperar" element={<PantallaSolicitarRecuperacion />} />
      <Route path="/admin/recuperar/nueva" element={<PantallaNuevaContrasena />} />
      <Route path="*" element={<main><h1>Página no encontrada</h1></main>} />
    </Routes>
  );
}
