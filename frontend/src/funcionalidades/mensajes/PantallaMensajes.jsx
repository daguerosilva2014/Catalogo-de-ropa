import { useEffect, useState } from 'react';
import { guardarMensajeConsulta, obtenerMensajeConsulta, restaurarMensajeConsulta } from './mensajesApi.js';

/** Edición del mensaje que el cliente envía por WhatsApp desde el carrito. */
export function PantallaMensajes() {
  const [datos, setDatos] = useState(null);
  const [errorCarga, setErrorCarga] = useState(null);

  useEffect(() => {
    obtenerMensajeConsulta().then(setDatos).catch((e) => setErrorCarga(e.message));
  }, []);

  return (
    <main>
      <h1>Mensajes de WhatsApp</h1>
      {errorCarga && <p role="alert">{errorCarga}</p>}
      {!errorCarga && datos === null && <p role="status">Cargando…</p>}
      {datos && <EditorMensaje datos={datos} onCambio={setDatos} />}
    </main>
  );
}

function EditorMensaje({ datos, onCambio }) {
  const [texto, setTexto] = useState(datos.texto);
  const [procesando, setProcesando] = useState(false);
  const [confirmandoRestaurar, setConfirmandoRestaurar] = useState(false);
  const [errorTexto, setErrorTexto] = useState(null);
  const [error, setError] = useState(null);
  const [confirmacion, setConfirmacion] = useState(null);

  async function ejecutar(operacion, mensajeExito) {
    setProcesando(true);
    setErrorTexto(null);
    setError(null);
    setConfirmacion(null);
    try {
      const nuevos = await operacion();
      // Se muestra el texto que guardó el servidor (sin espacios sobrantes, o el original al restaurar).
      setTexto(nuevos.texto);
      setConfirmandoRestaurar(false);
      setConfirmacion(mensajeExito);
      onCambio(nuevos);
    } catch (e) {
      if (e.campos?.texto) {
        setErrorTexto(e.campos.texto);
      } else {
        setError(e.message);
      }
    } finally {
      setProcesando(false);
    }
  }

  function guardar(evento) {
    evento.preventDefault();
    ejecutar(() => guardarMensajeConsulta(texto), 'Mensaje guardado.');
  }

  return (
    <>
      <h2>Consulta de compra</h2>
      <p className="ayuda">
        Es el mensaje que el cliente envía al negocio desde el carrito. Los datos entre llaves los completa el sistema.
      </p>

      <form onSubmit={guardar}>
        <div>
          <label htmlFor="texto">Texto del mensaje</label>
          <textarea id="texto" rows={7} required maxLength={1000} value={texto}
            onChange={(e) => setTexto(e.target.value)}
            aria-invalid={errorTexto ? true : undefined}
            aria-describedby={errorTexto ? 'texto-error marcadores' : 'marcadores'} />
          {errorTexto && <span id="texto-error" className="error-campo">{errorTexto}</span>}
        </div>

        <div id="marcadores">
          <p className="ayuda">Podés usar:</p>
          <ul className="lista-marcadores">
            {datos.marcadores.map((m) => (
              <li key={m.nombre}>
                <code>{`{${m.nombre}}`}</code>: {m.descripcion}{m.obligatorio && ' (obligatorio)'}
              </li>
            ))}
          </ul>
        </div>

        {error && <p role="alert">{error}</p>}
        {confirmacion && <p role="status" className="confirmacion">{confirmacion}</p>}
        <div className="acciones">
          <button type="submit" disabled={procesando}>{procesando ? 'Guardando…' : 'Guardar'}</button>
          {datos.modificado && !confirmandoRestaurar && (
            <button type="button" className="secundario" onClick={() => setConfirmandoRestaurar(true)}>
              Volver al texto original
            </button>
          )}
        </div>
      </form>

      {confirmandoRestaurar && (
        <div className="confirmar-restaurar">
          <p>¿Reemplazar tu texto por el original? No se puede deshacer.</p>
          <div className="acciones">
            <button type="button" disabled={procesando}
              onClick={() => ejecutar(restaurarMensajeConsulta, 'Se restauró el texto original.')}>
              {procesando ? 'Restaurando…' : 'Confirmar'}
            </button>
            <button type="button" className="secundario" onClick={() => setConfirmandoRestaurar(false)}>
              Cancelar
            </button>
          </div>
        </div>
      )}

      <h2>Vista previa del texto guardado</h2>
      <p className="ayuda">Con datos de ejemplo. Se actualiza al guardar.</p>
      <p className="vista-previa-mensaje">{datos.ejemplo}</p>
    </>
  );
}
