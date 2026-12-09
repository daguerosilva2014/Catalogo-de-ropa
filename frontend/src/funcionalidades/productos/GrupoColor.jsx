import { useState } from 'react';
import { eliminarVariante, renombrarColor } from './productosApi.js';
import { FormularioMovimientoStock } from '../inventario/FormularioMovimientoStock.jsx';

/** Las variantes de un color: su tabla de talles y stock, y la opción de renombrar el color. */
export function GrupoColor({ productoId, color, variantes, onCambio }) {
  const [renombrando, setRenombrando] = useState(false);

  return (
    <div className="grupo-color">
      <div className="encabezado-grupo">
        <h3>{color}</h3>
        {!renombrando && (
          <button type="button" className="secundario" onClick={() => setRenombrando(true)}
            aria-label={`Renombrar el color ${color}`}>
            Renombrar color
          </button>
        )}
      </div>
      {renombrando && (
        <FormularioRenombrarColor productoId={productoId} color={color}
          onTerminar={async (cambio) => {
            setRenombrando(false);
            if (cambio) await onCambio();
          }} />
      )}
      <table>
        <caption className="solo-lectores">Variantes de color {color}</caption>
        <thead>
          <tr>
            <th scope="col">Talle</th>
            <th scope="col">Stock</th>
            <th scope="col"><span className="solo-lectores">Acciones</span></th>
          </tr>
        </thead>
        <tbody>
          {variantes.map((variante) => (
            <FilaVariante key={variante.id} variante={variante} onCambio={onCambio} />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function FormularioRenombrarColor({ productoId, color, onTerminar }) {
  const [nuevo, setNuevo] = useState(color);
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await renombrarColor(productoId, color, nuevo);
      await onTerminar(true);
    } catch (e) {
      setError(e.campos?.nuevo ?? e.message);
      setEnviando(false);
    }
  }

  const id = `renombrar-${color}`;
  return (
    <form onSubmit={enviar} className="formulario-en-linea">
      <div>
        <label htmlFor={id}>Nuevo nombre del color «{color}»</label>
        <input id={id} required maxLength={30} autoFocus value={nuevo} onChange={(e) => setNuevo(e.target.value)} />
      </div>
      <button type="submit" disabled={enviando}>{enviando ? 'Guardando…' : 'Guardar'}</button>
      <button type="button" className="secundario" onClick={() => onTerminar(false)}>Cancelar</button>
      {error && <p role="alert">{error}</p>}
    </form>
  );
}

/**
 * Una variante con su stock y sus acciones. Ingreso y ajuste abren su formulario en una fila debajo;
 * eliminar pide confirmación en la misma fila.
 */
function FilaVariante({ variante, onCambio }) {
  const [accion, setAccion] = useState(null);
  const [eliminando, setEliminando] = useState(false);
  const [error, setError] = useState(null);
  const nombre = `${variante.color} talle ${variante.talle}`;

  function elegir(nuevaAccion) {
    setAccion(nuevaAccion);
    setError(null);
  }

  async function confirmarEliminacion() {
    setEliminando(true);
    setError(null);
    try {
      await eliminarVariante(variante.id);
      await onCambio();
    } catch (e) {
      setError(e.message);
      setEliminando(false);
      setAccion(null);
    }
  }

  async function terminarMovimiento(cambio) {
    setAccion(null);
    if (cambio) await onCambio();
  }

  return (
    <>
      <tr>
        <th scope="row">{variante.talle}</th>
        <td>{variante.stock === 0 ? 'Sin stock' : `${variante.stock} u.`}</td>
        <td className="celda-acciones">
          {accion !== 'eliminar' && (
            <span className="acciones">
              <button type="button" className="secundario" onClick={() => elegir('ingreso')}
                aria-label={`Registrar ingreso de ${nombre}`}>
                Ingreso
              </button>
              <button type="button" className="secundario" onClick={() => elegir('ajuste')}
                aria-label={`Ajustar stock de ${nombre}`}>
                Ajustar
              </button>
              <button type="button" className="secundario" onClick={() => elegir('eliminar')}
                aria-label={`Eliminar ${nombre}`}>
                Eliminar
              </button>
            </span>
          )}
          {accion === 'eliminar' && (
            <span className="acciones">
              <button type="button" onClick={confirmarEliminacion} disabled={eliminando}>
                {eliminando ? 'Eliminando…' : `Confirmar eliminación de ${nombre}`}
              </button>
              <button type="button" className="secundario" onClick={() => elegir(null)}>Cancelar</button>
            </span>
          )}
          {error && <p role="alert">{error}</p>}
        </td>
      </tr>
      {(accion === 'ingreso' || accion === 'ajuste') && (
        <tr>
          <td colSpan={3}>
            <FormularioMovimientoStock variante={variante} tipo={accion} onTerminar={terminarMovimiento} />
          </td>
        </tr>
      )}
    </>
  );
}
