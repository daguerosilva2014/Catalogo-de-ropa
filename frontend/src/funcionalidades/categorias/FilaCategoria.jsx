import { useState } from 'react';
import { eliminarCategoria, renombrarCategoria } from './categoriasApi.js';

/**
 * Una categoría de la lista. Tiene tres modos: verla, renombrarla, o confirmar que se quiere eliminar.
 * La confirmación es parte de la página (no un diálogo del navegador) para que sea accesible y fácil de probar.
 */
export function FilaCategoria({ categoria, onCambio }) {
  const [modo, setModo] = useState('ver');
  const [nombre, setNombre] = useState(categoria.nombre);
  const [procesando, setProcesando] = useState(false);
  const [error, setError] = useState(null);

  function cambiarModo(nuevoModo) {
    setModo(nuevoModo);
    setNombre(categoria.nombre);
    setError(null);
  }

  async function ejecutar(operacion) {
    setProcesando(true);
    setError(null);
    try {
      await operacion();
      setModo('ver');
      await onCambio();
    } catch (e) {
      setError(e.campos?.nombre ?? e.message);
    } finally {
      setProcesando(false);
    }
  }

  function guardar(evento) {
    evento.preventDefault();
    ejecutar(() => renombrarCategoria(categoria.id, nombre));
  }

  const idCampo = `categoria-${categoria.id}`;

  return (
    <li className="fila">
      {modo === 'ver' && (
        <>
          <span className="fila-texto">{categoria.nombre}</span>
          <div className="acciones">
            <button type="button" className="secundario" onClick={() => cambiarModo('editar')}
              aria-label={`Renombrar ${categoria.nombre}`}>
              Renombrar
            </button>
            <button type="button" className="secundario" onClick={() => cambiarModo('eliminar')}
              aria-label={`Eliminar ${categoria.nombre}`}>
              Eliminar
            </button>
          </div>
        </>
      )}

      {modo === 'editar' && (
        <form onSubmit={guardar} className="formulario-en-linea">
          <div>
            <label htmlFor={idCampo}>Nuevo nombre de «{categoria.nombre}»</label>
            <input id={idCampo} required maxLength={50} autoFocus value={nombre}
              onChange={(e) => setNombre(e.target.value)} />
          </div>
          <button type="submit" disabled={procesando}>{procesando ? 'Guardando…' : 'Guardar'}</button>
          <button type="button" className="secundario" onClick={() => cambiarModo('ver')}>Cancelar</button>
        </form>
      )}

      {modo === 'eliminar' && (
        <>
          <span className="fila-texto">¿Eliminar «{categoria.nombre}»?</span>
          <div className="acciones">
            <button type="button" disabled={procesando}
              onClick={() => ejecutar(() => eliminarCategoria(categoria.id))}>
              {procesando ? 'Eliminando…' : 'Confirmar eliminación'}
            </button>
            <button type="button" className="secundario" onClick={() => cambiarModo('ver')}>Cancelar</button>
          </div>
        </>
      )}

      {error && <p role="alert" className="fila-error">{error}</p>}
    </li>
  );
}
