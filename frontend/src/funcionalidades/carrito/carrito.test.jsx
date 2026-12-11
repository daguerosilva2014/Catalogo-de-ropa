import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';
import { formatearPrecio } from '../productos/formato.js';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

const REMERA = {
  id: 10,
  nombre: 'Remera básica',
  descripcion: null,
  categoria: { id: 2, nombre: 'Remeras' },
  precio: 20000,
  sinStock: false,
  variantes: [
    { id: 2, talle: 'S', color: 'Negro', disponible: true },
    { id: 3, talle: 'M', color: 'Negro', disponible: true },
  ],
  fotos: [{ color: 'Negro', url: '/imagenes/negro.jpg' }],
};

function item(varianteId, talle, cantidad, precio = 20000) {
  return {
    varianteId, productoId: 10, nombre: 'Remera básica', talle, color: 'Negro', precio,
    fotoUrl: '/imagenes/negro.jpg', cantidad,
  };
}

function guardar(items) {
  sessionStorage.setItem('carrito', JSON.stringify(items));
}

function guardado() {
  return JSON.parse(sessionStorage.getItem('carrito'));
}

function mostrar(ruta) {
  vi.stubGlobal('fetch', vi.fn(async () => json(200, REMERA)));
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <Rutas />
    </MemoryRouter>,
  );
}

// Intl separa el símbolo con un espacio no separable; toHaveTextContent normaliza solo el texto recibido.
function precio(valor) {
  return formatearPrecio(valor).replace(/\s/g, ' ');
}

afterEach(() => {
  vi.unstubAllGlobals();
  sessionStorage.clear();
});

describe('agregar al carrito desde el detalle', () => {
  it('pide elegir un talle y luego suma unidades de la variante', async () => {
    mostrar('/productos/10');

    const boton = await screen.findByRole('button', { name: 'Agregar al carrito' });
    expect(boton).toBeDisabled();
    expect(screen.getByText('Elegí un talle disponible para agregarlo.')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('radio', { name: 'M' }));
    fireEvent.click(boton);
    fireEvent.click(boton);

    expect(screen.getByRole('status')).toHaveTextContent('Agregado. Tenés 2 en el carrito.');
    expect(screen.getByRole('link', { name: 'Carrito (2)' })).toBeInTheDocument();
    expect(guardado()).toEqual([{ ...item(3, 'M', 2) }]);
  });

  it('no deja pasar de 10 unidades por variante', async () => {
    guardar([item(3, 'M', 9)]);
    mostrar('/productos/10');

    fireEvent.click(await screen.findByRole('radio', { name: 'M' }));
    const boton = screen.getByRole('button', { name: 'Agregar al carrito' });
    fireEvent.click(boton);

    expect(boton).toBeDisabled();
    expect(screen.getByText('Ya tenés 10 unidades, el máximo por talle y color.')).toBeInTheDocument();
    expect(guardado()[0].cantidad).toBe(10);
  });
});

describe('pantalla del carrito', () => {
  it('recupera el carrito guardado y muestra subtotales y total estimado', () => {
    guardar([item(2, 'S', 1), item(3, 'M', 2)]);
    mostrar('/carrito');

    const items = within(screen.getByRole('list', { name: 'Prendas en el carrito' })).getAllByRole('listitem');
    expect(items).toHaveLength(2);
    expect(items[1]).toHaveTextContent('Talle M · Color Negro');
    expect(items[1]).toHaveTextContent(`Subtotal: ${precio(40000)}`);
    expect(screen.getByText(/Total estimado/)).toHaveTextContent(precio(60000));
    expect(screen.getByRole('link', { name: 'Carrito (3)' })).toBeInTheDocument();
  });

  it('cambia cantidades y quita ítems', () => {
    guardar([item(2, 'S', 1), item(3, 'M', 2)]);
    mostrar('/carrito');

    const items = screen.getAllByRole('listitem');
    fireEvent.change(within(items[0]).getByLabelText('Cantidad'), { target: { value: '4' } });
    expect(screen.getByText(/Total estimado/)).toHaveTextContent(precio(120000));

    fireEvent.click(screen.getByRole('button', { name: 'Quitar Remera básica, talle M, color Negro' }));
    expect(screen.getAllByRole('listitem')).toHaveLength(1);
    expect(screen.getByRole('link', { name: 'Carrito (4)' })).toBeInTheDocument();
    expect(guardado()).toEqual([item(2, 'S', 4)]);
  });

  it('muestra el carrito vacío, también si lo guardado no se puede leer', () => {
    sessionStorage.setItem('carrito', '{roto');
    mostrar('/carrito');

    expect(screen.getByText('Tu carrito está vacío.')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Carrito (0)' })).toBeInTheDocument();
  });
});
