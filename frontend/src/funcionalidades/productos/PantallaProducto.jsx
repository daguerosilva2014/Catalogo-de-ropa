import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { modificarProducto, obtenerProducto } from './productosApi.js';
import { FormularioProducto } from './FormularioProducto.jsx';
import { NOMBRES_ESTADO } from './formato.js';
import { SeccionVariantes } from './SeccionVariantes.jsx';
import { SeccionFotos } from './SeccionFotos.jsx';
import { SeccionPublicacion } from './SeccionPublicacion.jsx';
import { HistorialMovimientos } from '../inventario/HistorialMovimientos.jsx';

/** Pantalla de una prenda: publicación, datos generales, variantes con su stock, fotos e historial. */
export function PantallaProducto() {
  const { id } = useParams();
  const [producto, setProducto] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    setProducto(null);
    setError(null);
    obtenerProducto(id).then(setProducto).catch((e) => setError(e.message));
  }, [id]);

  async function guardar(datos) {
    setProducto(await modificarProducto(id, datos));
  }

  async function recargar() {
    setProducto(await obtenerProducto(id));
  }

  return (
    <main>
      <p><Link to="/admin/productos">← Volver a prendas</Link></p>
      {error && <p role="alert">{error}</p>}
      {!error && producto === null && <p role="status">Cargando…</p>}
      {producto && (
        <>
          <div className="encabezado-pantalla">
            <h1>{producto.nombre}</h1>
            <span className={`etiqueta etiqueta-${producto.estado.toLowerCase()}`}>
              {NOMBRES_ESTADO[producto.estado]}
            </span>
          </div>
          <SeccionPublicacion producto={producto} onCambio={setProducto} />
          <h2>Datos generales</h2>
          {/* key: si cambia la prenda, el formulario se reinicia con sus datos. */}
          <FormularioProducto key={producto.id} producto={producto} textoBoton="Guardar cambios"
            onGuardar={guardar} />
          <SeccionVariantes producto={producto} onCambio={recargar} />
          <SeccionFotos producto={producto} onCambio={recargar} />
          {/* Cada vez que se recarga la prenda (por ejemplo, tras un ingreso) el historial se actualiza. */}
          <HistorialMovimientos productoId={producto.id} actualizacion={producto} />
        </>
      )}
    </main>
  );
}
