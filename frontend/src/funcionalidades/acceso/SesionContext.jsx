import { createContext, useContext, useEffect, useState } from 'react';
import { get, post } from '../../servicios/api.js';

const SesionContext = createContext(null);

const SIN_SESION = { estado: 'anonimo', correo: null };

/**
 * Guarda si el administrador tiene la sesión iniciada. La sesión real la mantiene el backend con una
 * cookie: este estado solo sirve para decidir qué pantalla mostrar.
 */
export function SesionProvider({ children }) {
  const [sesion, setSesion] = useState({ estado: 'cargando', correo: null });

  useEffect(() => {
    let vigente = true;
    consultarSesion().then((actual) => {
      if (vigente) setSesion(actual);
    });
    return () => {
      vigente = false;
    };
  }, []);

  async function iniciarSesion(correo, contrasena) {
    await post('/api/acceso/login', { correo, contrasena });
    setSesion(await consultarSesion());
  }

  async function cerrarSesion() {
    await post('/api/acceso/logout');
    setSesion(SIN_SESION);
  }

  return (
    <SesionContext.Provider value={{ ...sesion, iniciarSesion, cerrarSesion }}>
      {children}
    </SesionContext.Provider>
  );
}

export function useSesion() {
  const sesion = useContext(SesionContext);
  if (!sesion) {
    throw new Error('useSesion debe usarse dentro de SesionProvider');
  }
  return sesion;
}

async function consultarSesion() {
  try {
    const { correo } = await get('/api/acceso/sesion');
    return { estado: 'autenticado', correo };
  } catch {
    // Sin sesión (401) o sin conexión: se muestra la pantalla de acceso, que informa el error
    // si el servidor tampoco responde al intentar ingresar.
    return SIN_SESION;
  }
}
