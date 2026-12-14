import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { formatearPrecio } from '../productos/formato.js';
import { listarVentas, NOMBRES_CANAL } from './ventasApi.js';

const FECHA = new Intl.DateTimeFormat('es-AR', { dateStyle: 'short', timeStyle: 'short' });

/** Ventas de la más reciente a la más antigua, con búsqueda por nombre o teléfono del comprador. */
export function PantallaVentas() {
  const [texto, setTexto] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [pagina, setPagina] = useState(0);
  const [datos, setDatos] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    let vigente = true;
    setError(null);
    listarVentas(busqueda, pagina)
      .then((respuesta) => {
        if (vigente) setDatos(respuesta);
      })
      .catch((e) => {
        if (vigente) setError(e.message);
      });
    return () => {
      vigente = false;
    };
  }, [busqueda, pagina]);

  // Se busca al enviar el formulario, no con cada tecla, para no consultar al servidor por cada letra.
  function buscar(evento) {
    evento.preventDefault();
    setBusqueda(texto.trim());
    setPagina(0);
  }

  return (
    <main>
      <div className="encabezado-pantalla">
        <h1>Ventas</h1>
        <Link to="/admin/ventas/nueva" className="boton">Nueva venta</Link>
      </div>

      <form onSubmit={buscar} className="formulario-en-linea" role="search">
        <div className="campo-ancho">
          <label htmlFor="buscar-venta">Buscar por nombre o teléfono del comprador</label>
          <input id="buscar-venta" type="search" maxLength={120} value={texto}
            onChange={(e) => setTexto(e.target.value)} />
        </div>
        <button type="submit" className="secundario">Buscar</button>
      </form>

      {error && <p role="alert">{error}</p>}
      {!error && datos === null && <p role="status">Cargando…</p>}
      {datos?.ventas.length === 0 && (
        <p>{busqueda ? 'No hay ventas que coincidan con la búsqueda.' : 'Todavía no hay ventas registradas.'}</p>
      )}
      {datos?.ventas.length > 0 && (
        <>
          <div className="tabla-desplazable">
            <table>
              <caption className="solo-lectores">Ventas, de la más reciente a la más antigua</caption>
              <thead>
                <tr>
                  <th scope="col">Venta</th>
                  <th scope="col">Fecha</th>
                  <th scope="col">Comprador</th>
                  <th scope="col">Canal</th>
                  <th scope="col">Total</th>
                </tr>
              </thead>
              <tbody>
                {datos.ventas.map((venta) => (
                  <tr key={venta.id}>
                    <td>
                      <Link to={`/admin/ventas/${venta.id}`}>N.º {venta.id}</Link>
                      {venta.estado === 'ANULADA' && <> <span className="etiqueta etiqueta-anulada">Anulada</span></>}
                    </td>
                    <td>{FECHA.format(new Date(venta.fecha))}</td>
                    <td>
                      {venta.compradorNombre}
                      <br />
                      <span className="dato-secundario">{venta.compradorTelefono}</span>
                    </td>
                    <td>{NOMBRES_CANAL[venta.canal]}</td>
                    <td>{formatearPrecio(venta.total)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {datos.totalPaginas > 1 && (
            <nav className="paginacion" aria-label="Páginas de ventas">
              <button type="button" className="secundario" disabled={pagina === 0}
                onClick={() => setPagina(pagina - 1)}>
                Más recientes
              </button>
              <span>Página {pagina + 1} de {datos.totalPaginas}</span>
              <button type="button" className="secundario" disabled={pagina + 1 >= datos.totalPaginas}
                onClick={() => setPagina(pagina + 1)}>
                Más antiguas
              </button>
            </nav>
          )}
        </>
      )}
    </main>
  );
}
