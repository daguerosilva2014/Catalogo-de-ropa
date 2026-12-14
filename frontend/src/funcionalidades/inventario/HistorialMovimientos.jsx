import { useEffect, useState } from 'react';
import { obtenerHistorial } from './inventarioApi.js';

export const NOMBRES_MOVIMIENTO = {
  CARGA_INICIAL: 'Carga inicial',
  INGRESO: 'Ingreso',
  AJUSTE: 'Ajuste',
  VENTA: 'Venta',
  DEVOLUCION: 'Devolución',
  ANULACION: 'Anulación de venta',
};

const FECHA = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

/**
 * Historial de movimientos de stock de una prenda, de a una página por vez.
 * Cuando cambia "actualizacion" (por ejemplo, después de un ingreso) se vuelve a la primera página.
 */
export function HistorialMovimientos({ productoId, actualizacion }) {
  const [pagina, setPagina] = useState(0);
  const [datos, setDatos] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    setPagina(0);
  }, [actualizacion]);

  useEffect(() => {
    let vigente = true;
    setError(null);
    obtenerHistorial(productoId, pagina)
      .then((respuesta) => {
        if (vigente) setDatos(respuesta);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [productoId, pagina, actualizacion]);

  return (
    <section aria-labelledby="titulo-historial">
      <h2 id="titulo-historial">Historial de movimientos</h2>
      {error && <p role="alert">{error}</p>}
      {!error && datos === null && <p role="status">Cargando…</p>}
      {datos?.movimientos.length === 0 && <p>Todavía no hay movimientos de stock.</p>}
      {datos?.movimientos.length > 0 && (
        <>
          <div className="tabla-desplazable">
            <table>
              <caption className="solo-lectores">Movimientos de stock, del más reciente al más antiguo</caption>
              <thead>
                <tr>
                  <th scope="col">Fecha</th>
                  <th scope="col">Variante</th>
                  <th scope="col">Operación</th>
                  <th scope="col">Cambio</th>
                  <th scope="col">Stock resultante</th>
                  <th scope="col">Motivo</th>
                </tr>
              </thead>
              <tbody>
                {datos.movimientos.map((m) => (
                  <tr key={m.id}>
                    <td>{FECHA.format(new Date(m.fecha))}</td>
                    <td>{m.color} {m.talle}</td>
                    <td>{NOMBRES_MOVIMIENTO[m.tipo]}</td>
                    <td>{m.cambio > 0 ? `+${m.cambio}` : `−${Math.abs(m.cambio)}`}</td>
                    <td>{m.stockResultante}</td>
                    <td>{m.motivo ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {datos.totalPaginas > 1 && (
            <nav className="paginacion" aria-label="Páginas del historial">
              <button type="button" className="secundario" disabled={pagina === 0}
                onClick={() => setPagina(pagina - 1)}>
                Más recientes
              </button>
              <span>Página {pagina + 1} de {datos.totalPaginas}</span>
              <button type="button" className="secundario" disabled={pagina + 1 >= datos.totalPaginas}
                onClick={() => setPagina(pagina + 1)}>
                Más antiguos
              </button>
            </nav>
          )}
        </>
      )}
    </section>
  );
}
