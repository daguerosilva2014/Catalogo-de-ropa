import { useState } from 'react';
import { anularVenta } from './ventasApi.js';

/**
 * Anula una venta cargada por error. Por cada prenda se elige cuántas unidades vuelven al stock; se propone
 * reponer todo lo que no se devolvió, y se puede bajar (por ejemplo, a 0 si la prenda no volvió).
 */
export function FormularioAnulacion({ venta, onAnulada, onCancelar }) {
  const [cantidades, setCantidades] = useState(() =>
    Object.fromEntries(venta.items.map((item) => [item.id, String(item.disponiblesParaDevolver)])));
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);
  const [problemas, setProblemas] = useState([]);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    setProblemas([]);
    try {
      const items = venta.items.map((item) => ({
        itemVentaId: item.id,
        cantidadAReponer: Number(cantidades[item.id] || 0),
      }));
      onAnulada(await anularVenta(venta.id, items));
    } catch (e) {
      setError(e.message);
      setProblemas(e.errores?.length ? e.errores : Object.values(e.campos ?? {}));
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} aria-labelledby="titulo-anulacion">
      <h3 id="titulo-anulacion">Anular venta</h3>
      <p className="ayuda">
        Usalo solo si la venta se cargó por error. La anulación no se puede deshacer y la venta ya no admitirá
        devoluciones.
      </p>
      {venta.items.map((item) => (
        <div key={item.id}>
          <label htmlFor={`reponer-${item.id}`}>
            Unidades de {item.prenda} {item.color} {item.talle} que vuelven al stock
            (máximo {item.disponiblesParaDevolver})
          </label>
          <input id={`reponer-${item.id}`} type="number" min="0" max={item.disponiblesParaDevolver} step="1"
            value={cantidades[item.id]} onChange={(e) => setCantidades({ ...cantidades, [item.id]: e.target.value })} />
        </div>
      ))}
      {error && (
        <div role="alert">
          {error}
          {problemas.length > 0 && <ul>{problemas.map((p) => <li key={p}>{p}</li>)}</ul>}
        </div>
      )}
      <div className="acciones">
        <button type="submit" disabled={enviando}>{enviando ? 'Anulando…' : 'Confirmar anulación'}</button>
        <button type="button" className="secundario" onClick={onCancelar}>Cancelar</button>
      </div>
    </form>
  );
}
