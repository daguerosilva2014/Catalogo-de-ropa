import { useState } from 'react';
import { Link } from 'react-router';
import { post } from '../../servicios/api.js';

export function PantallaSolicitarRecuperacion() {
  const [correo, setCorreo] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [confirmacion, setConfirmacion] = useState(null);
  const [error, setError] = useState(null);

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setConfirmacion(null);
    setError(null);
    try {
      // El servidor responde siempre lo mismo, exista o no la cuenta.
      const { mensaje } = await post('/api/acceso/recuperacion', { correo });
      setConfirmacion(mensaje);
    } catch (e) {
      setError(e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <main>
      <h1>Recuperar contraseña</h1>
      <p>Ingresá el correo del administrador y te enviaremos un enlace para elegir una contraseña nueva.</p>
      <form onSubmit={enviar}>
        <div>
          <label htmlFor="correo">Correo</label>
          <input
            id="correo"
            type="email"
            autoComplete="username"
            required
            maxLength={254}
            value={correo}
            onChange={(e) => setCorreo(e.target.value)}
          />
        </div>
        {confirmacion && <p role="status" className="confirmacion">{confirmacion}</p>}
        {error && <p role="alert">{error}</p>}
        <button type="submit" disabled={enviando}>
          {enviando ? 'Enviando…' : 'Enviar enlace'}
        </button>
      </form>
      <p><Link to="/admin/login">Volver al acceso</Link></p>
    </main>
  );
}
