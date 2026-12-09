import { useEffect, useState } from 'react';

/** Página pública provisoria: indica si el backend responde, hasta que exista el catálogo. */
export function EstadoServidor() {
  const [estado, setEstado] = useState('Conectando con el servidor…');

  useEffect(() => {
    const controller = new AbortController();
    fetch('/api/estado', { signal: controller.signal })
      .then((response) => {
        if (!response.ok) throw new Error('No se pudo consultar el servidor');
        return response.json();
      })
      .then(() => setEstado('Conexión con el servidor disponible.'))
      .catch((error) => {
        if (error.name !== 'AbortError') setEstado('No se pudo conectar con el servidor.');
      });
    return () => controller.abort();
  }, []);

  return <main><h1>Catálogo de ropa</h1><p role="status">{estado}</p></main>;
}
