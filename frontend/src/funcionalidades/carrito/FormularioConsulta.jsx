import { useState } from 'react';
import { useCarrito } from './CarritoContext.jsx';
import { abrirWhatsapp, solicitarConsulta } from './carritoApi.js';

/**
 * Pide nombre y WhatsApp, verifica el carrito en el servidor y abre WhatsApp con la consulta armada. Si alguna
 * prenda cambió, entrega los problemas a la pantalla del carrito con onProblemas.
 */
export function FormularioConsulta({ onProblemas }) {
  const { items } = useCarrito();
  const [nombre, setNombre] = useState('');
  const [telefono, setTelefono] = useState('');
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento) {
    evento.preventDefault();
    setErrores({});
    setError(null);
    onProblemas([]);
    setEnviando(true);
    try {
      const { urlWhatsapp } = await solicitarConsulta(nombre, telefono, items);
      abrirWhatsapp(urlWhatsapp);
    } catch (e) {
      if (e.problemas.length > 0) {
        onProblemas(e.problemas);
      }
      setErrores(e.campos);
      setError(e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} aria-label="Consulta por WhatsApp" className="formulario-consulta">
      <h2>Consultar por WhatsApp</h2>
      <p className="ayuda">
        Te vamos a abrir WhatsApp con el mensaje listo para que lo envíes. No se guardan tus datos.
      </p>
      {error && <p role="alert">{error}</p>}
      <div>
        <label htmlFor="consulta-nombre">Tu nombre</label>
        <input id="consulta-nombre" value={nombre} onChange={(e) => setNombre(e.target.value)}
          autoComplete="name" maxLength={60} required
          aria-invalid={Boolean(errores.nombre)} aria-describedby={errores.nombre ? 'error-nombre' : undefined} />
        {errores.nombre && <p id="error-nombre" className="error-campo">{errores.nombre}</p>}
      </div>
      <div>
        <label htmlFor="consulta-telefono">Tu WhatsApp</label>
        <input id="consulta-telefono" type="tel" value={telefono} onChange={(e) => setTelefono(e.target.value)}
          autoComplete="tel-national" inputMode="tel" maxLength={30} required
          aria-invalid={Boolean(errores.telefono)}
          aria-describedby={errores.telefono ? 'ayuda-telefono error-telefono' : 'ayuda-telefono'} />
        <p id="ayuda-telefono" className="ayuda">Código de área y número, sin el 15. Por ejemplo: 11 2345 6789.</p>
        {errores.telefono && <p id="error-telefono" className="error-campo">{errores.telefono}</p>}
      </div>
      <button type="submit" disabled={enviando}>{enviando ? 'Verificando…' : 'Consultar por WhatsApp'}</button>
    </form>
  );
}
