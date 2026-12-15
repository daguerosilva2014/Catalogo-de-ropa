import { BrowserRouter, Outlet, Route, Routes } from 'react-router';
import { DisenioPublico } from '../publico/DisenioPublico.jsx';
import { PantallaCatalogo } from '../funcionalidades/catalogo/PantallaCatalogo.jsx';
import { PantallaProductoPublico } from '../funcionalidades/catalogo/PantallaProductoPublico.jsx';
import { PantallaCarrito } from '../funcionalidades/carrito/PantallaCarrito.jsx';
import { SesionProvider } from '../funcionalidades/acceso/SesionContext.jsx';
import { RutaProtegida } from '../funcionalidades/acceso/RutaProtegida.jsx';
import { PantallaLogin } from '../funcionalidades/acceso/PantallaLogin.jsx';
import { PanelInicio } from '../funcionalidades/acceso/PanelInicio.jsx';
import { DisenioPanel } from '../panel/DisenioPanel.jsx';
import { PantallaCategorias } from '../funcionalidades/categorias/PantallaCategorias.jsx';
import { PantallaProductos } from '../funcionalidades/productos/PantallaProductos.jsx';
import { PantallaNuevoProducto } from '../funcionalidades/productos/PantallaNuevoProducto.jsx';
import { PantallaProducto } from '../funcionalidades/productos/PantallaProducto.jsx';
import { PantallaVentas } from '../funcionalidades/ventas/PantallaVentas.jsx';
import { PantallaNuevaVenta } from '../funcionalidades/ventas/PantallaNuevaVenta.jsx';
import { PantallaVenta } from '../funcionalidades/ventas/PantallaVenta.jsx';
import { PantallaMensajes } from '../funcionalidades/mensajes/PantallaMensajes.jsx';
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
      {/* Páginas públicas: no necesitan sesión. */}
      <Route path="/" element={<DisenioPublico />}>
        <Route index element={<PantallaCatalogo />} />
        <Route path="productos/:id" element={<PantallaProductoPublico />} />
        <Route path="carrito" element={<PantallaCarrito />} />
      </Route>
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
          <Route path="ventas" element={<PantallaVentas />} />
          <Route path="ventas/nueva" element={<PantallaNuevaVenta />} />
          <Route path="ventas/:id" element={<PantallaVenta />} />
          <Route path="mensajes" element={<PantallaMensajes />} />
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
