import { useState } from 'react';
import { crearVariante } from './productosApi.js';
import { GrupoColor } from './GrupoColor.jsx';

export const TALLES = ['S', 'M', 'L', 'XL', 'XXL'];

/**
 * Variantes de la prenda agrupadas por color, y el formulario para agregar una nueva.
 * Después de cada cambio se llama a onCambio para volver a cargar la prenda desde el servidor.
 */
export function SeccionVariantes({ producto, onCambio }) {
  const grupos = agruparPorColor(producto.variantes);

  return (
    <section aria-labelledby="titulo-variantes">
      <h2 id="titulo-variantes">Variantes y stock</h2>
      {grupos.length === 0 && <p>Todavía no tiene variantes. Agregá la primera con el formulario de abajo.</p>}
      {grupos.map(({ color, variantes }) => (
        <GrupoColor key={color} productoId={producto.id} color={color} variantes={variantes} onCambio={onCambio} />
      ))}
      <FormularioVariante productoId={producto.id} colores={grupos.map((g) => g.color)} onCreada={onCambio} />
    </section>
  );
}

function FormularioVariante({ productoId, colores, onCreada }) {
  const [valores, setValores] = useState({ talle: 'M', color: '', stockInicial: '0' });
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);

  function cambiar(campo, valor) {
    setValores((anteriores) => ({ ...anteriores, [campo]: valor }));
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setErrores({});
    setError(null);
    try {
      await crearVariante(productoId, { ...valores, stockInicial: Number(valores.stockInicial) });
      // Se conserva el color: lo habitual es cargar varios talles del mismo color seguidos.
      setValores((anteriores) => ({ ...anteriores, stockInicial: '0' }));
      await onCreada();
    } catch (e) {
      setErrores(e.campos ?? {});
      setError(e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <>
      <h3>Agregar variante</h3>
      <form onSubmit={enviar} className="formulario-en-linea">
        <div>
          <label htmlFor="variante-talle">Talle</label>
          <select id="variante-talle" value={valores.talle} onChange={(e) => cambiar('talle', e.target.value)}>
            {TALLES.map((t) => <option key={t} value={t}>{t}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="variante-color">Color</label>
          {/* La lista sugiere los colores que ya tiene la prenda, para no escribirlos distinto. */}
          <input id="variante-color" list="colores-existentes" required maxLength={30} value={valores.color}
            onChange={(e) => cambiar('color', e.target.value)} />
          <datalist id="colores-existentes">
            {colores.map((c) => <option key={c} value={c} />)}
          </datalist>
          {errores.color && <span className="error-campo">{errores.color}</span>}
        </div>
        <div>
          <label htmlFor="variante-stock">Stock inicial</label>
          <input id="variante-stock" type="number" min="0" max="100000" step="1" required
            value={valores.stockInicial} onChange={(e) => cambiar('stockInicial', e.target.value)} />
          {errores.stockInicial && <span className="error-campo">{errores.stockInicial}</span>}
        </div>
        <button type="submit" disabled={enviando}>{enviando ? 'Agregando…' : 'Agregar variante'}</button>
        {error && <p role="alert">{error}</p>}
      </form>
    </>
  );
}

// El servidor ya envía las variantes ordenadas por color y talle; acá solo se agrupan.
function agruparPorColor(variantes) {
  const grupos = [];
  for (const variante of variantes) {
    const ultimo = grupos[grupos.length - 1];
    if (ultimo && ultimo.color === variante.color) {
      ultimo.variantes.push(variante);
    } else {
      grupos.push({ color: variante.color, variantes: [variante] });
    }
  }
  return grupos;
}
