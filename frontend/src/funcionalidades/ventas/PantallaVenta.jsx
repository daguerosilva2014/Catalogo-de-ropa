import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { formatearPrecio } from '../productos/formato.js';
import { NOMBRES_CANAL, obtenerVenta } from './ventasApi.js';
import { FormularioDevolucion } from './FormularioDevolucion.jsx';

const FECHA = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

/** Detalle de una venta con los datos de las prendas tal como eran al venderlas. */
export function PantallaVenta() {
  const { id } = useParams();
  const [venta, setVenta] = useState(null);
  const [error, setError] = useState(null);
  const [devolviendo, setDevolviendo] = useState(false);
  const [confirmacion, setConfirmacion] = useState(null);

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

  function devolucionRegistrada(actualizada) {
    setVenta(actualizada);
    setDevolviendo(false);
    setConfirmacion('Devolución registrada. Las unidades volvieron al stock.');
  }

  if (error) return <main><p role="alert">{error}</p></main>;
  if (!venta) return <main><p role="status">Cargando…</p></main>;

  return (
    <main>
      <p><Link to="/admin/ventas">← Volver a ventas</Link></p>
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
              <th scope="col">Devueltas</th>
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
                <td>{item.devueltas}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <p><strong>Total: {formatearPrecio(venta.total)}</strong></p>
      <p className="ayuda">Si se acordó un descuento por fuera del sistema, el importe cobrado puede ser menor.</p>

      <section aria-labelledby="titulo-devoluciones">
        <h2 id="titulo-devoluciones">Devoluciones</h2>
        {confirmacion && <p role="status" className="confirmacion">{confirmacion}</p>}
        {venta.devoluciones.length === 0 ? (
          <p>No hay devoluciones registradas.</p>
        ) : (
          <ul className="lista">
            {venta.devoluciones.map((devolucion) => (
              <li key={devolucion.id} className="fila">
                <span className="fila-texto">
                  {FECHA.format(new Date(devolucion.fecha))}:{' '}
                  {devolucion.items.map((devuelto) => {
                    const item = venta.items.find((i) => i.id === devuelto.itemVentaId);
                    return `${devuelto.cantidad} × ${item.prenda} ${item.color} ${item.talle}`;
                  }).join(', ')}
                </span>
                <span className="dato-secundario">{devolucion.motivo ?? 'Sin motivo'}</span>
              </li>
            ))}
          </ul>
        )}
        {devolviendo ? (
          <FormularioDevolucion venta={venta} onRegistrada={devolucionRegistrada}
            onCancelar={() => setDevolviendo(false)} />
        ) : venta.items.some((item) => item.disponiblesParaDevolver > 0) ? (
          <button type="button" className="secundario"
            onClick={() => { setDevolviendo(true); setConfirmacion(null); }}>
            Registrar devolución
          </button>
        ) : (
          <p className="ayuda">Ya se devolvieron todas las unidades vendidas.</p>
        )}
      </section>
    </main>
  );
}
