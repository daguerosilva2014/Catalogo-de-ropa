import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';
import { formatearPrecio } from '../productos/formato.js';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

const CATEGORIAS = [{ id: 1, nombre: 'Buzos' }, { id: 2, nombre: 'Remeras' }];
const PRODUCTOS = [
  { id: 10, nombre: 'Remera básica', categoria: CATEGORIAS[1], precio: 20000, fotoUrl: '/imagenes/a.jpg', sinStock: false },
  { id: 11, nombre: 'Buzo liso', categoria: CATEGORIAS[0], precio: 35000, fotoUrl: null, sinStock: true },
];

/** Backend falso del catálogo: registra las rutas pedidas y responde según la función recibida. */
function backendFalso(responderProductos = () => json(200, PRODUCTOS)) {
  const fetchFalso = vi.fn(async (ruta) => {
    if (ruta === '/api/catalogo/categorias') return json(200, CATEGORIAS);
    if (ruta.startsWith('/api/catalogo/productos')) return responderProductos(ruta);
    return new Response(null, { status: 404 });
  });
  fetchFalso.rutasDeProductos = () => fetchFalso.mock.calls.map(([ruta]) => ruta)
    .filter((ruta) => ruta.startsWith('/api/catalogo/productos'));
  return fetchFalso;
}

function mostrar(ruta = '/') {
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <Rutas />
    </MemoryRouter>,
  );
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('catálogo público', () => {
  it('muestra las prendas con su precio, un enlace al detalle y si están sin stock', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();

    const lista = await screen.findByRole('list', { name: 'Prendas' });
    const remera = within(lista).getByRole('link', { name: /Remera básica/ });
    expect(remera).toHaveAttribute('href', '/productos/10');
    // Intl separa el símbolo con un espacio no separable; toHaveTextContent normaliza solo el texto recibido.
    expect(remera).toHaveTextContent(formatearPrecio(20000).replace(/\s/g, ' '));
    expect(remera).not.toHaveTextContent('Sin stock');
    expect(within(lista).getByRole('link', { name: /Buzo liso/ })).toHaveTextContent('Sin stock');
  });

  it('al elegir una categoría la marca y pide solo sus prendas', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Remeras' }));

    expect(await screen.findByRole('button', { name: 'Remeras', pressed: true })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Todas', pressed: false })).toBeInTheDocument();
    expect(fetchFalso.rutasDeProductos()).toContain('/api/catalogo/productos?categoria=2');
  });

  it('aplica los filtros de precio y talle conservando la categoría', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/?categoria=2');

    fireEvent.change(await screen.findByLabelText('Precio desde'), { target: { value: '1000' } });
    fireEvent.change(screen.getByLabelText('Precio hasta'), { target: { value: '30000' } });
    fireEvent.change(screen.getByLabelText('Talle disponible'), { target: { value: 'M' } });
    fireEvent.click(screen.getByRole('button', { name: 'Filtrar' }));

    await screen.findByRole('list', { name: 'Prendas' });
    expect(fetchFalso.rutasDeProductos().at(-1))
      .toBe('/api/catalogo/productos?categoria=2&precioMin=1000&precioMax=30000&talle=M');
  });

  it('toma los filtros de la URL al abrir la página', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/?talle=L&precioMax=5000');

    expect(await screen.findByLabelText('Talle disponible')).toHaveValue('L');
    expect(screen.getByLabelText('Precio hasta')).toHaveValue(5000);
    expect(fetchFalso.rutasDeProductos()).toEqual(['/api/catalogo/productos?precioMax=5000&talle=L']);
  });

  it('distingue un catálogo vacío de filtros sin resultados', async () => {
    vi.stubGlobal('fetch', backendFalso(() => json(200, [])));
    mostrar();
    expect(await screen.findByText('Todavía no hay prendas publicadas.')).toBeInTheDocument();
  });

  it('informa cuando ninguna prenda coincide con los filtros', async () => {
    vi.stubGlobal('fetch', backendFalso(() => json(200, [])));
    mostrar('/?talle=XXL');
    expect(await screen.findByText('No hay prendas que coincidan con los filtros.')).toBeInTheDocument();
  });

  it('muestra el error de un filtro inválido', async () => {
    vi.stubGlobal('fetch', backendFalso(() => json(400, {
      detail: 'Revisá los datos ingresados.',
      campos: { rangoDePrecios: 'El precio mínimo no puede ser mayor que el máximo.' },
    })));
    mostrar('/?precioMin=5000&precioMax=1000');

    expect(await screen.findByRole('alert')).toHaveTextContent('El precio mínimo no puede ser mayor que el máximo.');
  });
});
