import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { formatearPrecio } from '../productos/formato.js';
import { NOMBRES_CANAL, obtenerVenta } from './ventasApi.js';

const FECHA = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

/** Detalle de una venta con los datos de las prendas tal como eran al venderlas. */
export function PantallaVenta() {
  const { id } = useParams();
  const [venta, setVenta] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let vigente = true;
    setError(null);
    obtenerVenta(id)
      .then((respuesta) => {
        if (vigente) setVenta(respuesta);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [id]);

  if (error) return <main><p role="alert">{error}</p></main>;
  if (!venta) return <main><p role="status">Cargando…</p></main>;

  return (
    <main>
      <p><Link to="/admin/ventas/nueva">Registrar otra venta</Link></p>
      <h1>Venta n.º {venta.id}</h1>
      <dl>
        <dt>Fecha</dt>
        <dd>{FECHA.format(new Date(venta.fecha))}</dd>
        <dt>Comprador</dt>
        <dd>{venta.compradorNombre} ({venta.compradorTelefono})</dd>
        <dt>Canal</dt>
        <dd>{NOMBRES_CANAL[venta.canal]}</dd>
      </dl>
      <div className="tabla-desplazable">
        <table>
          <caption className="solo-lectores">Prendas vendidas</caption>
          <thead>
            <tr>
              <th scope="col">Prenda</th>
              <th scope="col">Variante</th>
              <th scope="col">Cantidad</th>
              <th scope="col">Precio unitario</th>
              <th scope="col">Subtotal</th>
            </tr>
          </thead>
          <tbody>
            {venta.items.map((item) => (
              <tr key={item.id}>
                <td>{item.prenda}</td>
                <td>{item.color} {item.talle}</td>
                <td>{item.cantidad}</td>
                <td>{formatearPrecio(item.precioUnitario)}</td>
                <td>{formatearPrecio(item.subtotal)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p><strong>Total: {formatearPrecio(venta.total)}</strong></p>
      <p className="ayuda">Si se acordó un descuento por fuera del sistema, el importe cobrado puede ser menor.</p>
    </main>
  );
}
