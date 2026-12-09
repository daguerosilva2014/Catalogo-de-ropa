import { Link, useNavigate } from 'react-router';
import { crearProducto } from './productosApi.js';
import { FormularioProducto } from './FormularioProducto.jsx';

export function PantallaNuevoProducto() {
  const navigate = useNavigate();

  // Al crearla se pasa a su pantalla, donde después se agregan variantes y fotos.
  async function crear(datos) {
    const producto = await crearProducto(datos);
    navigate(`/admin/productos/${producto.id}`, { replace: true });
  }

  return (
    <main>
      <p><Link to="/admin/productos">← Volver a prendas</Link></p>
      <h1>Nueva prenda</h1>
      <FormularioProducto textoBoton="Crear borrador" onGuardar={crear} />
    </main>
  );
}
