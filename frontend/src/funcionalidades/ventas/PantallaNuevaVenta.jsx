import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { formatearPrecio } from '../productos/formato.js';
import { NOMBRES_CANAL, registrarVenta } from './ventasApi.js';
import { SelectorVariante } from './SelectorVariante.jsx';

/**
 * Registra una venta en un solo paso: se cargan el comprador, el canal y las prendas, y al confirmar el
 * backend la guarda y descuenta el stock. No existen ventas en borrador.
 */
export function PantallaNuevaVenta() {
  const navigate = useNavigate();
  const [compradorNombre, setCompradorNombre] = useState('');
  const [compradorTelefono, setCompradorTelefono] = useState('');
  const [canal, setCanal] = useState('WHATSAPP');
  const [lineas, setLineas] = useState([]);
  const [enviando, setEnviando] = useState(false);
  const [campos, setCampos] = useState({});
  const [error, setError] = useState(null);
  const [problemas, setProblemas] = useState([]);

  // Cada variante va una sola vez (el backend rechaza las repetidas): si ya está, se suma la cantidad.
  function agregar(variante, cantidad) {
    setLineas((actuales) => {
      const existente = actuales.find((l) => l.varianteId === variante.varianteId);
      if (existente) {
        return actuales.map((l) => (l === existente ? { ...l, cantidad: l.cantidad + cantidad } : l));
      }
      return [...actuales, { ...variante, cantidad }];
    });
  }

  function quitar(varianteId) {
    setLineas((actuales) => actuales.filter((l) => l.varianteId !== varianteId));
  }

  const total = lineas.reduce((suma, l) => suma + (l.precio ?? 0) * l.cantidad, 0);

  async function confirmar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setCampos({});
    setError(null);
    setProblemas([]);
    try {
      const venta = await registrarVenta({
        compradorNombre,
        compradorTelefono,
        canal,
        items: lineas.map((l) => ({ varianteId: l.varianteId, cantidad: l.cantidad })),
      });
      navigate(`/admin/ventas/${venta.id}`, { replace: true });
    } catch (e) {
      setCampos(e.campos ?? {});
      setError(e.message);
      setProblemas(e.errores ?? []);
      setEnviando(false);
    }
  }

  return (
    <main>
      <p><Link to="/admin/ventas">← Volver a ventas</Link></p>
      <h1>Nueva venta</h1>

      <section aria-labelledby="titulo-prendas">
        <h2 id="titulo-prendas">Prendas</h2>
        <SelectorVariante onAgregar={agregar} />
        {lineas.length === 0 ? (
          <p>Todavía no agregaste prendas.</p>
        ) : (
          <div className="tabla-desplazable">
            <table>
              <caption className="solo-lectores">Prendas de la venta</caption>
              <thead>
                <tr>
                  <th scope="col">Prenda</th>
                  <th scope="col">Variante</th>
                  <th scope="col">Cantidad</th>
                  <th scope="col">Precio unitario</th>
                  <th scope="col">Subtotal</th>
                  <th scope="col"><span className="solo-lectores">Acciones</span></th>
                </tr>
              </thead>
              <tbody>
                {lineas.map((l) => (
                  <tr key={l.varianteId}>
                    <td>{l.prenda}</td>
                    <td>{l.color} {l.talle}</td>
                    <td>
                      {l.cantidad}
                      {l.cantidad > l.stock && <span className="error-campo"> (hay {l.stock} disponibles)</span>}
                    </td>
                    <td>{formatearPrecio(l.precio)}</td>
                    <td>{l.precio == null ? '—' : formatearPrecio(l.precio * l.cantidad)}</td>
                    <td className="celda-acciones">
                      <button type="button" className="secundario" onClick={() => quitar(l.varianteId)}
                        aria-label={`Quitar ${l.prenda} ${l.color} ${l.talle}`}>
                        Quitar
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {campos.items && <p className="error-campo">{campos.items}</p>}
        {campos.sinVariantesRepetidas && <p className="error-campo">{campos.sinVariantesRepetidas}</p>}
      </section>

      <form onSubmit={confirmar} aria-labelledby="titulo-comprador">
        <h2 id="titulo-comprador">Comprador</h2>
        <div>
          <label htmlFor="compradorNombre">Nombre</label>
          <input id="compradorNombre" required maxLength={120} value={compradorNombre}
            onChange={(e) => setCompradorNombre(e.target.value)} aria-invalid={Boolean(campos.compradorNombre)} />
          {campos.compradorNombre && <span className="error-campo">{campos.compradorNombre}</span>}
        </div>
        <div>
          <label htmlFor="compradorTelefono">Teléfono</label>
          <input id="compradorTelefono" type="tel" inputMode="tel" required maxLength={30}
            value={compradorTelefono} onChange={(e) => setCompradorTelefono(e.target.value)}
            aria-invalid={Boolean(campos.compradorTelefono)} aria-describedby="ayuda-telefono" />
          <p id="ayuda-telefono" className="ayuda">Código de área y número, sin el 15. Por ejemplo: 11 2345 6789.</p>
          {campos.compradorTelefono && <span className="error-campo">{campos.compradorTelefono}</span>}
        </div>
        <div>
          <label htmlFor="canal">Canal</label>
          <select id="canal" value={canal} onChange={(e) => setCanal(e.target.value)}>
            {Object.entries(NOMBRES_CANAL).map(([valor, nombre]) => (
              <option key={valor} value={valor}>{nombre}</option>
            ))}
          </select>
        </div>

        <p><strong>Total: {formatearPrecio(total)}</strong></p>
        <p className="ayuda">Al confirmar se descuenta el stock de todas las prendas.</p>
        {error && (
          <div role="alert">
            {error}
            {problemas.length > 0 && <ul>{problemas.map((p) => <li key={p}>{p}</li>)}</ul>}
          </div>
        )}
        <div className="acciones">
          <button type="submit" disabled={enviando || lineas.length === 0}>
            {enviando ? 'Confirmando…' : 'Confirmar venta'}
          </button>
          <Link to="/admin/ventas">Cancelar</Link>
        </div>
      </form>
    </main>
  );
}
