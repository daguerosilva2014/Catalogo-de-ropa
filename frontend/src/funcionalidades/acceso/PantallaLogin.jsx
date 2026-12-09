import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router';
import { useSesion } from './SesionContext.jsx';

export function PantallaLogin() {
  const { estado, iniciarSesion } = useSesion();
  const navigate = useNavigate();
  const ubicacion = useLocation();
  const [correo, setCorreo] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [error, setError] = useState(null);

  const destino = ubicacion.state?.desde ?? '/admin';

  if (estado === 'cargando') {
    return <p role="status">Cargando…</p>;
  }
  if (estado === 'autenticado') {
    return <Navigate to={destino} replace />;
  }

  async function enviar(evento) {
    evento.preventDefault();
    setEnviando(true);
    setError(null);
    try {
      await iniciarSesion(correo, contrasena);
      navigate(destino, { replace: true });
    } catch (e) {
      // El backend devuelve mensajes pensados para mostrarse (credenciales inválidas, límite de intentos).
      setError(e.message);
      setEnviando(false);
    }
  }

  return (
    <main>
      <h1>Acceso al panel</h1>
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
        <div>
          <label htmlFor="contrasena">Contraseña</label>
          <input
            id="contrasena"
            type="password"
            autoComplete="current-password"
            required
            value={contrasena}
            onChange={(e) => setContrasena(e.target.value)}
          />
        </div>
        {error && <p role="alert">{error}</p>}
        <button type="submit" disabled={enviando}>
          {enviando ? 'Ingresando…' : 'Ingresar'}
        </button>
      </form>
      <p><Link to="/admin/recuperar">¿Olvidaste tu contraseña?</Link></p>
    </main>
  );
}
