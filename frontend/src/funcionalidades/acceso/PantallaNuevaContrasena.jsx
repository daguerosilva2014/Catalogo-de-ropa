import { useState } from 'react';
import { Link, useLocation } from 'react-router';
import { post } from '../../servicios/api.js';
import { incumplimientosContrasena } from './politicaContrasena.js';

// El token llega en el fragmento (#token=...) del enlace del correo: el navegador no lo envía al servidor
// al abrir la página, así que no queda en los registros de acceso.
function leerToken(fragmento) {
  return new URLSearchParams(fragmento.replace(/^#/, '')).get('token');
}

export function PantallaNuevaContrasena() {
  const token = leerToken(useLocation().hash);
  const [contrasena, setContrasena] = useState('');
  const [repeticion, setRepeticion] = useState('');
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState([]);
  const [enlaceInvalido, setEnlaceInvalido] = useState(null);
  const [cambiada, setCambiada] = useState(false);

  if (!token) {
    return <EnlaceInvalido mensaje="El enlace no es válido. Pedí uno nuevo." />;
  }
  if (enlaceInvalido) {
    return <EnlaceInvalido mensaje={enlaceInvalido} />;
  }
  if (cambiada) {
    return (
      <main>
        <h1>Contraseña actualizada</h1>
        <p role="status" className="confirmacion">Tu contraseña se cambió. Las sesiones abiertas se cerraron.</p>
        <p><Link to="/admin/login">Ingresar al panel</Link></p>
      </main>
    );
  }

  async function enviar(evento) {
    evento.preventDefault();
    const pendientes = incumplimientosContrasena(contrasena);
    if (contrasena !== repeticion) {
      pendientes.push('Las contraseñas no coinciden.');
    }
    setErrores(pendientes);
    if (pendientes.length > 0) {
      return;
    }

    setEnviando(true);
    try {
      await post('/api/acceso/recuperacion/confirmar', { token, nuevaContrasena: contrasena });
      setCambiada(true);
    } catch (e) {
      if (e.status === 400) {
        setEnlaceInvalido(e.message);
      } else {
        // 422 trae la lista de requisitos incumplidos; los demás errores, solo un mensaje.
        setErrores(e.errores.length > 0 ? e.errores : [e.message]);
      }
      setEnviando(false);
    }
  }

  return (
    <main>
      <h1>Elegir contraseña nueva</h1>
      <p id="requisitos">
        Entre 8 y 64 caracteres, con al menos una mayúscula, una minúscula, un número y un carácter especial.
      </p>
      <form onSubmit={enviar} noValidate>
        <div>
          <label htmlFor="contrasena">Contraseña nueva</label>
          <input
            id="contrasena"
            type="password"
            autoComplete="new-password"
            aria-describedby="requisitos"
            value={contrasena}
            onChange={(e) => setContrasena(e.target.value)}
          />
        </div>
        <div>
          <label htmlFor="repeticion">Repetir contraseña</label>
          <input
            id="repeticion"
            type="password"
            autoComplete="new-password"
            value={repeticion}
            onChange={(e) => setRepeticion(e.target.value)}
          />
        </div>
        {errores.length > 0 && (
          <div role="alert">
            <p>Revisá la contraseña:</p>
            <ul>
              {errores.map((error) => <li key={error}>{error}</li>)}
            </ul>
          </div>
        )}
        <button type="submit" disabled={enviando}>
          {enviando ? 'Guardando…' : 'Guardar contraseña'}
        </button>
      </form>
    </main>
  );
}

function EnlaceInvalido({ mensaje }) {
  return (
    <main>
      <h1>Enlace no válido</h1>
      <p role="alert">{mensaje}</p>
      <p><Link to="/admin/recuperar">Pedir un enlace nuevo</Link></p>
    </main>
  );
}
