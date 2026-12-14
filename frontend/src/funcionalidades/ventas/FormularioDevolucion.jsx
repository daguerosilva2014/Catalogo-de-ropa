import { useState } from 'react';
import { registrarDevolucion } from './ventasApi.js';

/**
 * Registra una devolución de una o varias prendas de la venta. Solo se envían las prendas con cantidad mayor
 * que cero. onRegistrada recibe la venta actualizada; onCancelar cierra el formulario.
 */
export function FormularioDevolucion({ venta, onRegistrada, onCancelar }) {
  const devolvibles = venta.items.filter((item) => item.disponiblesParaDevolver > 0);
  const [cantidades, setCantidades] = useState({});
  const [motivo, setMotivo] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);
  const [problemas, setProblemas] = useState([]);

  async function enviar(evento) {
    evento.preventDefault();
    const items = devolvibles
      .map((item) => ({ itemVentaId: item.id, cantidad: Number(cantidades[item.id] ?? 0) }))
      .filter((item) => item.cantidad > 0);
    if (items.length === 0) {
      setError('Indicá cuántas unidades se devuelven de al menos una prenda.');
      setProblemas([]);
      return;
    }
    setEnviando(true);
    setError(null);
    setProblemas([]);
    try {
      onRegistrada(await registrarDevolucion(venta.id, { motivo, items }));
    } catch (e) {
      setError(e.message);
      setProblemas(e.errores?.length ? e.errores : Object.values(e.campos ?? {}));
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} aria-labelledby="titulo-nueva-devolucion">
      <h3 id="titulo-nueva-devolucion">Nueva devolución</h3>
      <p className="ayuda">Solo se registran las prendas que vuelven al stock para venderse de nuevo.</p>
      {devolvibles.map((item) => (
        <div key={item.id}>
          <label htmlFor={`devolver-${item.id}`}>
            {item.prenda} {item.color} {item.talle} (se pueden devolver {item.disponiblesParaDevolver})
          </label>
          <input id={`devolver-${item.id}`} type="number" min="0" max={item.disponiblesParaDevolver} step="1"
            value={cantidades[item.id] ?? '0'}
            onChange={(e) => setCantidades({ ...cantidades, [item.id]: e.target.value })} />
        </div>
      ))}
      <div>
        <label htmlFor="motivo-devolucion">Motivo (opcional)</label>
        <input id="motivo-devolucion" maxLength={150} placeholder="Por ejemplo: no le quedó bien"
          value={motivo} onChange={(e) => setMotivo(e.target.value)} />
      </div>
      {error && (
        <div role="alert">
          {error}
          {problemas.length > 0 && <ul>{problemas.map((p) => <li key={p}>{p}</li>)}</ul>}
        </div>
      )}
      <div className="acciones">
        <button type="submit" disabled={enviando}>{enviando ? 'Registrando…' : 'Registrar devolución'}</button>
        <button type="button" className="secundario" onClick={onCancelar}>Cancelar</button>
      </div>
    </form>
  );
}
