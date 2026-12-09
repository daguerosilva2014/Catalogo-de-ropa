import { useState } from 'react';
import { despublicarProducto, publicarProducto } from './productosApi.js';

/**
 * Estado de publicación de la prenda: qué le falta para publicarse y los botones para publicar o despublicar.
 * onCambio recibe la prenda actualizada que devuelve el servidor.
 */
export function SeccionPublicacion({ producto, onCambio }) {
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState([]);
  const publicada = producto.estado === 'PUBLICADO';
  const faltantes = producto.requisitosFaltantes;

  async function cambiarEstado(accion) {
    setEnviando(true);
    setErrores([]);
    try {
      onCambio(await accion(producto.id));
    } catch (e) {
      // 422 trae la lista de lo que falta; los demás errores, solo un mensaje.
      setErrores(e.errores.length > 0 ? e.errores : [e.message]);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <section aria-labelledby="titulo-publicacion">
      <h2 id="titulo-publicacion">Publicación</h2>
      {publicada && (
        <p className="ayuda">Se muestra en el catálogo. Para quitar datos, variantes o fotos necesarios, despublicala primero.</p>
      )}
      {!publicada && faltantes.length === 0 && <p className="ayuda">Tiene todo lo necesario para publicarse.</p>}
      {!publicada && faltantes.length > 0 && (
        <>
          <p className="ayuda">Para publicarla falta:</p>
          <ul aria-label="Requisitos que faltan para publicar">
            {faltantes.map((faltante) => <li key={faltante}>{faltante}</li>)}
          </ul>
        </>
      )}
      {publicada ? (
        <button type="button" className="secundario" disabled={enviando}
          onClick={() => cambiarEstado(despublicarProducto)}>
          {enviando ? 'Despublicando…' : 'Despublicar'}
        </button>
      ) : (
        <button type="button" disabled={enviando || faltantes.length > 0}
          onClick={() => cambiarEstado(publicarProducto)}>
          {enviando ? 'Publicando…' : 'Publicar'}
        </button>
      )}
      {errores.length > 0 && (
        <div role="alert">
          <ul>
            {errores.map((error) => <li key={error}>{error}</li>)}
          </ul>
        </div>
      )}
    </section>
  );
}
