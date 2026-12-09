import { useCallback, useEffect, useState } from 'react';
import { crearCategoria, listarCategorias } from './categoriasApi.js';
import { FilaCategoria } from './FilaCategoria.jsx';

export function PantallaCategorias() {
  const [categorias, setCategorias] = useState(null);
  const [errorCarga, setErrorCarga] = useState(null);

  // Después de cada cambio se vuelve a pedir la lista: así se ve siempre lo que guardó el servidor.
  const cargar = useCallback(async () => {
    try {
      setCategorias(await listarCategorias());
      setErrorCarga(null);
    } catch (e) {
      setErrorCarga(e.message);
    }
  }, []);

  useEffect(() => {
    cargar();
  }, [cargar]);

  return (
    <main>
      <h1>Categorías</h1>
      <FormularioNuevaCategoria onCreada={cargar} />

      <h2>Categorías existentes</h2>
      {errorCarga && <p role="alert">{errorCarga}</p>}
      {!errorCarga && categorias === null && <p role="status">Cargando…</p>}
      {categorias?.length === 0 && <p>Todavía no hay categorías.</p>}
      {categorias?.length > 0 && (
        <ul className="lista">
          {categorias.map((categoria) => (
            <FilaCategoria key={categoria.id} categoria={categoria} onCambio={cargar} />
          ))}
        </ul>
      )}
    </main>
  );
}

function FormularioNuevaCategoria({ onCreada }) {
  const [nombre, setNombre] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [errorNombre, setErrorNombre] = useState(null);
  const [error, setError] = useState(null);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setErrorNombre(null);
    setError(null);
    try {
      await crearCategoria(nombre);
      setNombre('');
      await onCreada();
    } catch (e) {
      if (e.campos?.nombre) {
        setErrorNombre(e.campos.nombre);
      } else {
        setError(e.message);
      }
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} className="formulario-en-linea">
      <div>
        <label htmlFor="nueva-categoria">Nueva categoría</label>
        <input
          id="nueva-categoria"
          required
          maxLength={50}
          value={nombre}
          onChange={(e) => setNombre(e.target.value)}
          aria-invalid={errorNombre ? true : undefined}
          aria-describedby={errorNombre ? 'nueva-categoria-error' : undefined}
        />
        {errorNombre && <span id="nueva-categoria-error" className="error-campo">{errorNombre}</span>}
      </div>
      <button type="submit" disabled={enviando}>{enviando ? 'Agregando…' : 'Agregar'}</button>
      {error && <p role="alert">{error}</p>}
    </form>
  );
}
