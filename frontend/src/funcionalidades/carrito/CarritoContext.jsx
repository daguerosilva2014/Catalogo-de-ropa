import { createContext, useContext, useEffect, useState } from 'react';

const CarritoContext = createContext(null);

const CLAVE = 'carrito';
export const MAXIMO_POR_VARIANTE = 10;

/**
 * Ítems del carrito: { varianteId, productoId, nombre, talle, color, precio, fotoUrl, cantidad }. Guarda lo
 * necesario para mostrarse sin consultar al servidor. Se conserva en sessionStorage: sobrevive a la navegación
 * y a recargar la página, pero no a cerrar la pestaña. No reserva stock.
 */
export function CarritoProvider({ children }) {
  const [items, setItems] = useState(leerGuardado);

  useEffect(() => {
    sessionStorage.setItem(CLAVE, JSON.stringify(items));
  }, [items]);

  /** Suma una unidad de la variante, sin pasar del máximo. */
  function agregar(variante) {
    setItems((actuales) => {
      const existente = actuales.find((i) => i.varianteId === variante.varianteId);
      if (!existente) return [...actuales, { ...variante, cantidad: 1 }];
      return actuales.map((i) => i.varianteId === variante.varianteId
        ? { ...i, cantidad: Math.min(i.cantidad + 1, MAXIMO_POR_VARIANTE) }
        : i);
    });
  }

  function cambiarCantidad(varianteId, cantidad) {
    const valida = Math.min(Math.max(cantidad, 1), MAXIMO_POR_VARIANTE);
    setItems((actuales) => actuales.map((i) => i.varianteId === varianteId ? { ...i, cantidad: valida } : i));
  }

  /** Reemplaza el precio guardado por el vigente que informó el servidor. */
  function actualizarPrecio(varianteId, precio) {
    setItems((actuales) => actuales.map((i) => i.varianteId === varianteId ? { ...i, precio } : i));
  }

  function quitar(varianteId) {
    setItems((actuales) => actuales.filter((i) => i.varianteId !== varianteId));
  }

  function cantidadDe(varianteId) {
    return items.find((i) => i.varianteId === varianteId)?.cantidad ?? 0;
  }

  const unidades = items.reduce((suma, i) => suma + i.cantidad, 0);
  const total = items.reduce((suma, i) => suma + i.precio * i.cantidad, 0);

  return (
    <CarritoContext.Provider value={{
      items, unidades, total, agregar, cambiarCantidad, actualizarPrecio, quitar, cantidadDe,
    }}>
      {children}
    </CarritoContext.Provider>
  );
}

export function useCarrito() {
  const carrito = useContext(CarritoContext);
  if (!carrito) {
    throw new Error('useCarrito debe usarse dentro de CarritoProvider');
  }
  return carrito;
}

// Si lo guardado no se puede leer (por ejemplo, fue editado a mano), se empieza con el carrito vacío.
function leerGuardado() {
  try {
    const guardado = JSON.parse(sessionStorage.getItem(CLAVE));
    return Array.isArray(guardado) ? guardado : [];
  } catch {
    return [];
  }
}
