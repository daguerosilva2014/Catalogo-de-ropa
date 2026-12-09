import { useEffect, useState } from 'react';
import { listarCategorias } from '../categorias/categoriasApi.js';

const VACIO = { nombre: '', descripcion: '', categoriaId: '', precio: '' };

/**
 * Formulario de los datos generales de una prenda, para crearla o modificarla.
 * Recibe la operación a ejecutar (onGuardar) y muestra los errores que devuelva el servidor.
 */
export function FormularioProducto({ producto, textoBoton, onGuardar }) {
  const [valores, setValores] = useState(() => valoresIniciales(producto));
  const [categorias, setCategorias] = useState([]);
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);
  const [guardado, setGuardado] = useState(false);

  useEffect(() => {
    listarCategorias()
      .then(setCategorias)
      .catch((e) => setError(`No se pudieron cargar las categorías: ${e.message}`));
  }, []);

  function cambiar(campo, valor) {
    setValores((anteriores) => ({ ...anteriores, [campo]: valor }));
    setGuardado(false);
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setErrores({});
    setError(null);
    try {
      await onGuardar({
        nombre: valores.nombre,
        descripcion: valores.descripcion,
        // Los campos vacíos se envían como null: en un borrador pueden faltar.
        categoriaId: valores.categoriaId === '' ? null : Number(valores.categoriaId),
        precio: valores.precio === '' ? null : Number(valores.precio),
      });
      setGuardado(true);
    } catch (e) {
      setErrores(e.campos ?? {});
      setError(e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar}>
      <Campo id="nombre" etiqueta="Nombre" error={errores.nombre}>
        <input id="nombre" required maxLength={120} value={valores.nombre}
          onChange={(e) => cambiar('nombre', e.target.value)} {...atributosError('nombre', errores)} />
      </Campo>
      <Campo id="descripcion" etiqueta="Descripción" error={errores.descripcion}>
        <textarea id="descripcion" rows={4} maxLength={2000} value={valores.descripcion}
          onChange={(e) => cambiar('descripcion', e.target.value)} {...atributosError('descripcion', errores)} />
      </Campo>
      <Campo id="categoriaId" etiqueta="Categoría" error={errores.categoriaId}>
        <select id="categoriaId" value={valores.categoriaId}
          onChange={(e) => cambiar('categoriaId', e.target.value)} {...atributosError('categoriaId', errores)}>
          <option value="">Sin categoría</option>
          {categorias.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
        </select>
      </Campo>
      <Campo id="precio" etiqueta="Precio (en pesos)" error={errores.precio}>
        <input id="precio" type="number" min="0.01" step="0.01" inputMode="decimal" value={valores.precio}
          onChange={(e) => cambiar('precio', e.target.value)} {...atributosError('precio', errores)} />
      </Campo>
      <p className="ayuda">
        Podés guardarla incompleta como borrador. Para publicarla hacen falta todos los datos.
      </p>
      {error && <p role="alert">{error}</p>}
      {guardado && <p role="status" className="confirmacion">Cambios guardados.</p>}
      <button type="submit" disabled={enviando}>{enviando ? 'Guardando…' : textoBoton}</button>
    </form>
  );
}

function Campo({ id, etiqueta, error, children }) {
  return (
    <div>
      <label htmlFor={id}>{etiqueta}</label>
      {children}
      {error && <span id={`${id}-error`} className="error-campo">{error}</span>}
    </div>
  );
}

// Cada campo usa como id el mismo nombre que la API, así el error del servidor se asocia directo.
function atributosError(campo, errores) {
  return errores[campo] ? { 'aria-invalid': true, 'aria-describedby': `${campo}-error` } : {};
}

function valoresIniciales(producto) {
  if (!producto) return VACIO;
  return {
    nombre: producto.nombre,
    descripcion: producto.descripcion ?? '',
    categoriaId: producto.categoria ? String(producto.categoria.id) : '',
    precio: producto.precio == null ? '' : String(producto.precio),
  };
}
