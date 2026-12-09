import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

const ORDEN_TALLES = ['S', 'M', 'L', 'XL', 'XXL'];

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/**
 * Backend falso de una prenda (id 1) con las reglas de variantes del real: color con las mayúsculas
 * existentes, sin talle y color repetidos, y sin eliminar variantes con movimientos (stock inicial > 0).
 */
function backendFalso(variantesIniciales = []) {
  let variantes = variantesIniciales.map((v) => ({ conMovimientos: v.stock > 0, ...v }));
  let siguienteId = 100;
  const mismoColor = (a, b) => a.trim().toLowerCase() === b.trim().toLowerCase();
  const ordenadas = () => [...variantes].sort((a, b) =>
    a.color.toLowerCase().localeCompare(b.color.toLowerCase())
      || ORDEN_TALLES.indexOf(a.talle) - ORDEN_TALLES.indexOf(b.talle));

  return vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    const cuerpo = opciones.body ? JSON.parse(opciones.body) : null;
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/categorias') return json(200, []);
    if (ruta.includes('/movimientos')) return json(200, { movimientos: [], pagina: 0, totalPaginas: 0 });
    if (ruta === '/api/admin/productos/1') {
      return json(200, {
        id: 1, nombre: 'Remera', descripcion: null, categoria: null, precio: null, estado: 'BORRADOR',
        variantes: ordenadas().map(({ id, talle, color, stock }) => ({ id, talle, color, stock })),
        fotos: [], requisitosFaltantes: [],
      });
    }
    if (ruta === '/api/admin/productos/1/variantes') {
      const color = variantes.find((v) => mismoColor(v.color, cuerpo.color))?.color ?? cuerpo.color.trim();
      if (variantes.some((v) => v.talle === cuerpo.talle && mismoColor(v.color, color))) {
        return json(409, { detail: `La prenda ya tiene la variante ${color} talle ${cuerpo.talle}.` });
      }
      const nueva = { id: siguienteId++, talle: cuerpo.talle, color, stock: cuerpo.stockInicial,
        conMovimientos: cuerpo.stockInicial > 0 };
      variantes.push(nueva);
      return json(201, nueva);
    }
    if (ruta === '/api/admin/productos/1/colores/renombrar') {
      variantes = variantes.map((v) => (mismoColor(v.color, cuerpo.actual) ? { ...v, color: cuerpo.nuevo.trim() } : v));
      return new Response(null, { status: 204 });
    }
    if (ruta.startsWith('/api/admin/variantes/') && metodo === 'DELETE') {
      const id = Number(ruta.split('/').pop());
      const variante = variantes.find((v) => v.id === id);
      if (variante.conMovimientos) {
        return json(409, { detail: `No se puede eliminar la variante ${variante.color} talle ${variante.talle} `
          + 'porque tiene movimientos de stock. Si no la vas a vender más, ajustá su stock a 0.' });
      }
      variantes = variantes.filter((v) => v.id !== id);
      return new Response(null, { status: 204 });
    }
    return new Response(null, { status: 404 });
  });
}

function mostrar() {
  render(
    <MemoryRouter initialEntries={['/admin/productos/1']}>
      <Rutas />
    </MemoryRouter>,
  );
}

function agregarVariante(talle, color, stock) {
  fireEvent.change(screen.getByLabelText('Talle'), { target: { value: talle } });
  fireEvent.change(screen.getByLabelText('Color'), { target: { value: color } });
  fireEvent.change(screen.getByLabelText('Stock inicial'), { target: { value: String(stock) } });
  fireEvent.click(screen.getByRole('button', { name: 'Agregar variante' }));
}

function tablaDelColor(color) {
  return screen.getByRole('table', { name: `Variantes de color ${color}` });
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('variantes de una prenda', () => {
  it('muestra las variantes agrupadas por color, con su stock', async () => {
    vi.stubGlobal('fetch', backendFalso([
      { id: 1, talle: 'M', color: 'Negro', stock: 3 },
      { id: 2, talle: 'L', color: 'Negro', stock: 0 },
      { id: 3, talle: 'S', color: 'Blanco', stock: 1 },
    ]));
    mostrar();

    const negro = await screen.findByRole('table', { name: 'Variantes de color Negro' });
    const filas = within(negro).getAllByRole('row').slice(1);
    expect(filas.map((f) => f.textContent)).toEqual([
      expect.stringContaining('M3 u.'),
      expect.stringContaining('LSin stock'),
    ]);
    expect(tablaDelColor('Blanco')).toBeInTheDocument();
  });

  it('avisa cuando la prenda todavía no tiene variantes', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();

    expect(await screen.findByText(/Todavía no tiene variantes/)).toBeInTheDocument();
  });

  it('agrega variantes, conserva el color para seguir cargando y muestra los repetidos', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();
    await screen.findByLabelText('Color');

    agregarVariante('M', 'Negro', 4);
    await screen.findByRole('table', { name: 'Variantes de color Negro' });
    expect(screen.getByLabelText('Color')).toHaveValue('Negro');
    expect(screen.getByLabelText('Stock inicial')).toHaveValue(0);

    agregarVariante('M', 'negro', 1);
    expect(await screen.findByRole('alert')).toHaveTextContent('La prenda ya tiene la variante Negro talle M.');
  });

  it('renombra un color', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, talle: 'M', color: 'Negor', stock: 1 }]));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Renombrar el color Negor' }));
    fireEvent.change(screen.getByLabelText('Nuevo nombre del color «Negor»'), { target: { value: 'Negro' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByRole('table', { name: 'Variantes de color Negro' })).toBeInTheDocument();
    expect(screen.queryByRole('table', { name: 'Variantes de color Negor' })).not.toBeInTheDocument();
  });

  it('elimina con confirmación una variante sin movimientos', async () => {
    vi.stubGlobal('fetch', backendFalso([
      { id: 1, talle: 'M', color: 'Negro', stock: 0 },
      { id: 2, talle: 'L', color: 'Negro', stock: 0 },
    ]));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar Negro talle M' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar eliminación de Negro talle M' }));

    await vi.waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Eliminar Negro talle M' })).not.toBeInTheDocument());
    expect(screen.getByRole('button', { name: 'Eliminar Negro talle L' })).toBeInTheDocument();
  });

  it('explica por qué no se puede eliminar una variante con movimientos', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, talle: 'M', color: 'Negro', stock: 2 }]));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar Negro talle M' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar eliminación de Negro talle M' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('ajustá su stock a 0');
    expect(screen.getByRole('button', { name: 'Eliminar Negro talle M' })).toBeInTheDocument();
  });
});
