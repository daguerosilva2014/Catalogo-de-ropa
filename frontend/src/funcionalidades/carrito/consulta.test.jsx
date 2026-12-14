import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';
import { formatearPrecio } from '../productos/formato.js';
import { abrirWhatsapp } from './carritoApi.js';

// La navegación real a WhatsApp no existe en jsdom: se reemplaza por una función espía.
vi.mock('./carritoApi.js', async (original) => ({ ...(await original()), abrirWhatsapp: vi.fn() }));

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

function item(varianteId, talle, cantidad) {
  return {
    varianteId, productoId: 10, nombre: 'Remera básica', talle, color: 'Negro', precio: 20000,
    fotoUrl: null, cantidad,
  };
}

/** Muestra el carrito con dos ítems; el backend falso responde la consulta con la función recibida. */
function mostrarCarrito(responderConsulta) {
  sessionStorage.setItem('carrito', JSON.stringify([item(2, 'S', 1), item(3, 'M', 2)]));
  const fetchFalso = vi.fn(async (ruta, opciones) => {
    if (ruta === '/api/catalogo/consultas') return responderConsulta(JSON.parse(opciones.body));
    return new Response(null, { status: 401 });
  });
  vi.stubGlobal('fetch', fetchFalso);
  render(
    <MemoryRouter initialEntries={['/carrito']}>
      <Rutas />
    </MemoryRouter>,
  );
  return fetchFalso;
}

function completarYEnviar(nombre = 'Ana', telefono = '11 2345 6789') {
  fireEvent.change(screen.getByLabelText('Tu nombre'), { target: { value: nombre } });
  fireEvent.change(screen.getByLabelText('Tu WhatsApp'), { target: { value: telefono } });
  fireEvent.click(screen.getByRole('button', { name: 'Consultar por WhatsApp' }));
}

// Intl separa el símbolo con un espacio no separable; toHaveTextContent normaliza solo el texto recibido.
function precio(valor) {
  return formatearPrecio(valor).replace(/\s/g, ' ');
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.clearAllMocks();
  sessionStorage.clear();
});

describe('consulta por WhatsApp desde el carrito', () => {
  it('envía el carrito con los precios mostrados y abre el enlace recibido', async () => {
    let enviado;
    mostrarCarrito((cuerpo) => {
      enviado = cuerpo;
      return json(200, { urlWhatsapp: 'https://wa.me/549110000?text=Hola' });
    });

    completarYEnviar();

    await vi.waitFor(() => expect(abrirWhatsapp).toHaveBeenCalledWith('https://wa.me/549110000?text=Hola'));
    expect(enviado).toEqual({
      nombre: 'Ana',
      telefono: '11 2345 6789',
      items: [
        { varianteId: 2, cantidad: 1, precioMostrado: 20000 },
        { varianteId: 3, cantidad: 2, precioMostrado: 20000 },
      ],
    });
  });

  it('marca cada ítem con su problema y actualiza los precios cambiados', async () => {
    mostrarCarrito(() => json(409, {
      detail: 'Revisá el carrito: algunas prendas cambiaron.',
      problemas: [
        { varianteId: 2, tipo: 'SIN_STOCK', mensaje: 'No hay unidades suficientes.', precioActual: null },
        { varianteId: 3, tipo: 'PRECIO_CAMBIADO', mensaje: 'El precio cambió a $ 22.000,00.', precioActual: 22000 },
      ],
    }));

    completarYEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent('Revisá el carrito: algunas prendas cambiaron.');
    expect(screen.getByRole('list', { name: 'Avisos de Remera básica, talle S, color Negro' }))
      .toHaveTextContent('No hay unidades suficientes.');
    expect(screen.getByRole('list', { name: 'Avisos de Remera básica, talle M, color Negro' }))
      .toHaveTextContent('El precio cambió a $ 22.000,00.');
    // 1 × 20.000 + 2 × 22.000
    expect(screen.getByText(/Total estimado/)).toHaveTextContent(precio(64000));
    expect(JSON.parse(sessionStorage.getItem('carrito'))[1].precio).toBe(22000);
    expect(abrirWhatsapp).not.toHaveBeenCalled();
  });

  it('al ajustar un ítem descarta su aviso', async () => {
    mostrarCarrito(() => json(409, {
      detail: 'Revisá el carrito: algunas prendas cambiaron.',
      problemas: [{ varianteId: 3, tipo: 'SIN_STOCK', mensaje: 'No hay unidades suficientes.', precioActual: null }],
    }));
    completarYEnviar();
    const avisos = await screen.findByRole('list', { name: 'Avisos de Remera básica, talle M, color Negro' });

    const itemM = avisos.closest('li.carrito-item');
    fireEvent.change(within(itemM).getByLabelText('Cantidad'), { target: { value: '1' } });

    expect(screen.queryByRole('list', { name: /Avisos de/ })).not.toBeInTheDocument();
  });

  it('muestra junto al campo el error del teléfono', async () => {
    mostrarCarrito(() => json(400, {
      detail: 'Revisá los datos ingresados.',
      campos: { telefono: 'Ingresá el código de área y el número, sin el 15.' },
    }));

    completarYEnviar('Ana', '11 15 2345 6789');

    const campo = screen.getByLabelText('Tu WhatsApp');
    await vi.waitFor(() => expect(campo).toHaveAttribute('aria-invalid', 'true'));
    expect(campo).toHaveAccessibleDescription(/sin el 15\. Por ejemplo.*Ingresá el código de área/);
  });

  it('informa si las consultas no están disponibles', async () => {
    mostrarCarrito(() => json(503, {
      detail: 'Las consultas por WhatsApp no están disponibles en este momento. Probá más tarde.',
    }));

    completarYEnviar();

    expect(await screen.findByRole('alert')).toHaveTextContent('no están disponibles en este momento');
    expect(screen.getByRole('button', { name: 'Consultar por WhatsApp' })).toBeEnabled();
  });
});
