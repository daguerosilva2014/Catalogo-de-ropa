import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { FILTROS, listarCategoriasPublicas, listarProductosPublicos } from './catalogoApi.js';
import { formatearPrecio } from '../productos/formato.js';
import { TALLES } from '../productos/SeccionVariantes.jsx';

/**
 * Catálogo público: categorías, filtros de precio y talle, y las prendas publicadas. Los filtros viven en la
 * URL (?categoria=1&talle=M), así se pueden compartir y el botón «atrás» del navegador los respeta.
 */
export function PantallaCatalogo() {
  const [parametros, setParametros] = useSearchParams();
  const filtros = Object.fromEntries(FILTROS.map((nombre) => [nombre, parametros.get(nombre) ?? '']));
  // Una clave de texto: el efecto se vuelve a ejecutar solo cuando cambia algún filtro.
  const claveFiltros = FILTROS.map((nombre) => filtros[nombre]).join('|');

  const [categorias, setCategorias] = useState([]);
  const [productos, setProductos] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    listarCategoriasPublicas().then(setCategorias).catch((e) => setError(e.message));
  }, []);

  useEffect(() => {
    // Si los filtros cambian antes de que llegue la respuesta anterior, esa respuesta se descarta.
    let vigente = true;
    setProductos(null);
    setError(null);
    listarProductosPublicos(filtros)
      .then((lista) => vigente && setProductos(lista))
      .catch((e) => vigente && setError(Object.values(e.campos)[0] ?? e.message));
    return () => { vigente = false; };
    // Depende de claveFiltros y no de filtros: ese objeto se crea de nuevo en cada render.
  }, [claveFiltros]);

  function aplicar(cambios) {
    const nuevos = new URLSearchParams(parametros);
    for (const [nombre, valor] of Object.entries(cambios)) {
      if (valor) nuevos.set(nombre, valor);
      else nuevos.delete(nombre);
    }
    setParametros(nuevos);
  }

  const hayFiltros = FILTROS.some((nombre) => filtros[nombre]);
  // La categoría se ve en la navegación; el resumen de «Filtros» cuenta solo los del formulario.
  const filtrosDelFormulario = ['precioMin', 'precioMax', 'talle'].filter((nombre) => filtros[nombre]).length;

  return (
    <main className="catalogo">
      <h1 className="solo-lectores">Catálogo</h1>
      <NavegacionCategorias categorias={categorias} actual={filtros.categoria}
        onElegir={(id) => aplicar({ categoria: id })} />
      <div className="catalogo-barra">
        {/* Plegados para que en el celular las prendas queden a la vista. */}
        <details className="filtros">
          <summary>Filtros{filtrosDelFormulario > 0 && ` (${filtrosDelFormulario})`}</summary>
          {/* key: si los filtros cambian desde la URL (por ejemplo, con «atrás»), el formulario se reinicia. */}
          <FormularioFiltros key={claveFiltros} filtros={filtros} onAplicar={aplicar} />
        </details>
        {productos?.length > 0 && (
          <p className="catalogo-cantidad">{productos.length} {productos.length === 1 ? 'prenda' : 'prendas'}</p>
        )}
      </div>

      {error && <p role="alert">{error}</p>}
      {!error && productos === null && <p role="status">Cargando…</p>}
      {productos?.length === 0 && (
        <p>{hayFiltros ? 'No hay prendas que coincidan con los filtros.' : 'Todavía no hay prendas publicadas.'}</p>
      )}
      {productos?.length > 0 && (
        <ul className="tarjetas" aria-label="Prendas">
          {productos.map((producto, i) => <TarjetaProducto key={producto.id} producto={producto} orden={i} />)}
        </ul>
      )}
    </main>
  );
}

function NavegacionCategorias({ categorias, actual, onElegir }) {
  if (categorias.length === 0) return null;
  const opciones = [{ id: '', nombre: 'Todas' }, ...categorias];
  return (
    <nav aria-label="Categorías">
      <ul className="categorias">
        {opciones.map((categoria) => {
          const elegida = String(categoria.id) === actual;
          return (
            <li key={categoria.id}>
              <button type="button" className={elegida ? 'categoria categoria-elegida' : 'categoria'}
                aria-pressed={elegida} onClick={() => onElegir(String(categoria.id))}>
                {categoria.nombre}
              </button>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}

function FormularioFiltros({ filtros, onAplicar }) {
  const [valores, setValores] = useState({
    precioMin: filtros.precioMin, precioMax: filtros.precioMax, talle: filtros.talle,
  });

  function cambiar(campo, valor) {
    setValores((anteriores) => ({ ...anteriores, [campo]: valor }));
  }

  function enviar(evento) {
    evento.preventDefault();
    onAplicar(valores);
  }

  return (
    <form onSubmit={enviar} className="formulario-filtros" aria-label="Filtros">
      <div>
        <label htmlFor="filtro-precio-min">Precio desde</label>
        <input id="filtro-precio-min" type="number" min="0" step="any" inputMode="decimal"
          value={valores.precioMin} onChange={(e) => cambiar('precioMin', e.target.value)} />
      </div>
      <div>
        <label htmlFor="filtro-precio-max">Precio hasta</label>
        <input id="filtro-precio-max" type="number" min="0" step="any" inputMode="decimal"
          value={valores.precioMax} onChange={(e) => cambiar('precioMax', e.target.value)} />
      </div>
      <div>
        <label htmlFor="filtro-talle">Talle disponible</label>
        <select id="filtro-talle" value={valores.talle} onChange={(e) => cambiar('talle', e.target.value)}>
          <option value="">Todos</option>
          {TALLES.map((talle) => <option key={talle} value={talle}>{talle}</option>)}
        </select>
      </div>
      <button type="submit">Filtrar</button>
      <button type="button" className="secundario"
        onClick={() => onAplicar({ precioMin: '', precioMax: '', talle: '' })}>
        Quitar filtros
      </button>
    </form>
  );
}

function TarjetaProducto({ producto, orden }) {
  return (
    // --orden escalona la entrada de las primeras tarjetas (ver estilos.css).
    <li style={{ '--orden': Math.min(orden, 8) }}>
      <Link to={`/productos/${producto.id}`} className="tarjeta">
        <span className="tarjeta-foto">
          {/* alt vacío: el nombre de la prenda ya está en el texto del enlace. */}
          {producto.fotoUrl
            ? <img src={producto.fotoUrl} alt="" loading="lazy" />
            : <span className="sin-foto" aria-hidden="true">Sin foto</span>}
          {producto.sinStock && <span className="etiqueta-agotado">Sin stock</span>}
        </span>
        <span className="tarjeta-nombre">{producto.nombre}</span>
        <span className="tarjeta-precio">{formatearPrecio(producto.precio)}</span>
      </Link>
    </li>
  );
}
