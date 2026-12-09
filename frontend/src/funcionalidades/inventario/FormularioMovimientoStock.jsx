import { useState } from 'react';
import { registrarAjuste, registrarIngreso } from './inventarioApi.js';

/**
 * Registra un ingreso (suma unidades) o un ajuste (corrige al stock real, con motivo) de una variante.
 * onTerminar(true) avisa que el stock cambió; onTerminar(false), que se canceló.
 */
export function FormularioMovimientoStock({ variante, tipo, onTerminar }) {
  const esAjuste = tipo === 'ajuste';
  const [cantidad, setCantidad] = useState(esAjuste ? String(variante.stock) : '1');
  const [motivo, setMotivo] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);
  const nombre = `${variante.color} talle ${variante.talle}`;
  const prefijo = `${tipo}-${variante.id}`;

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setErrores({});
    setError(null);
    try {
      if (esAjuste) {
        await registrarAjuste(variante.id, Number(cantidad), motivo);
      } else {
        await registrarIngreso(variante.id, Number(cantidad));
      }
      await onTerminar(true);
    } catch (e) {
      setErrores(e.campos ?? {});
      setError(e.message);
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} className="formulario-en-linea" aria-label={`${esAjuste ? 'Ajuste' : 'Ingreso'} de ${nombre}`}>
      <div>
        <label htmlFor={`${prefijo}-cantidad`}>
          {esAjuste ? 'Stock real (cantidad contada)' : 'Unidades que ingresan'}
        </label>
        <input id={`${prefijo}-cantidad`} type="number" step="1" min={esAjuste ? 0 : 1} max="100000" required
          autoFocus value={cantidad} onChange={(e) => setCantidad(e.target.value)} />
        {(errores.cantidad || errores.cantidadFinal) && (
          <span className="error-campo">{errores.cantidad ?? errores.cantidadFinal}</span>
        )}
      </div>
      {esAjuste && (
        <div className="campo-ancho">
          <label htmlFor={`${prefijo}-motivo`}>Motivo</label>
          <input id={`${prefijo}-motivo`} required maxLength={200} placeholder="Por ejemplo: conteo físico, prenda dañada"
            value={motivo} onChange={(e) => setMotivo(e.target.value)} />
          {errores.motivo && <span className="error-campo">{errores.motivo}</span>}
        </div>
      )}
      <button type="submit" disabled={enviando}>
        {enviando ? 'Guardando…' : esAjuste ? 'Guardar ajuste' : 'Registrar ingreso'}
      </button>
      <button type="button" className="secundario" onClick={() => onTerminar(false)}>Cancelar</button>
      {error && <p role="alert">{error}</p>}
    </form>
  );
}
