import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';
import { formatearPrecio } from './formato.js';

const CATEGORIAS = [{ id: 1, nombre: 'Remeras' }, { id: 2, nombre: 'Buzos' }];

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/** Backend falso de prendas: guarda en memoria y exige el nombre, como el real. */
function backendFalso(iniciales = []) {
  let productos = [...iniciales];
  let siguienteId = 100;
  const llamadas = [];

  const fetchFalso = vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    const cuerpo = opciones.body ? JSON.parse(opciones.body) : null;
    llamadas.push({ ruta, metodo, cuerpo });
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/categorias') return json(200, CATEGORIAS);
    if (ruta.includes('/movimientos')) return json(200, { movimientos: [], pagina: 0, totalPaginas: 0 });
    if (ruta === '/api/admin/productos' && metodo === 'GET') return json(200, productos);

    if (cuerpo && !cuerpo.nombre.trim()) {
      return json(400, { detail: 'Revisá los datos ingresados.', campos: { nombre: 'Completá este dato.' } });
    }
    const aRespuesta = (id, datos) => ({
      id,
      nombre: datos.nombre.trim(),
      descripcion: datos.descripcion || null,
      categoria: CATEGORIAS.find((c) => c.id === datos.categoriaId) ?? null,
      precio: datos.precio,
      estado: 'BORRADOR',
      variantes: [],
      fotos: [], requisitosFaltantes: [],
    });
    if (ruta === '/api/admin/productos' && metodo === 'POST') {
      const nuevo = aRespuesta(siguienteId++, cuerpo);
      productos.push(nuevo);
      return json(201, nuevo);
    }
    const id = Number(ruta.split('/').pop());
    const existente = productos.find((p) => p.id === id);
    if (!existente) return json(404, { detail: 'La prenda no existe.' });
    if (metodo === 'GET') return json(200, existente);
    if (metodo === 'PUT') {
      const modificado = aRespuesta(id, cuerpo);
      productos = productos.map((p) => (p.id === id ? modificado : p));
      return json(200, modificado);
    }
    return new Response(null, { status: 405 });
  });
  fetchFalso.llamadas = llamadas;
  return fetchFalso;
}

function mostrar(ruta) {
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <Rutas />
    </MemoryRouter>,
  );
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('formatearPrecio', () => {
  it('muestra pesos argentinos o avisa que falta el precio', () => {
    // Intl separa el símbolo con un espacio especial (no separable); se normaliza para comparar.
    expect(formatearPrecio(19999.9).replace(/\s/g, ' ')).toBe('$ 19.999,90');
    expect(formatearPrecio(null)).toBe('Sin precio');
  });
});

describe('pantallas de prendas', () => {
  it('lista las prendas con su categoría, precio y estado', async () => {
    vi.stubGlobal('fetch', backendFalso([
      { id: 1, nombre: 'Remera básica', categoria: CATEGORIAS[0], precio: 20000, estado: 'BORRADOR' },
      { id: 2, nombre: 'Buzo', categoria: null, precio: null, estado: 'BORRADOR' },
    ]));
    mostrar('/admin/productos');

    expect(await screen.findByRole('link', { name: 'Remera básica' })).toHaveAttribute('href', '/admin/productos/1');
    expect(screen.getByText('Sin categoría')).toBeInTheDocument();
    expect(screen.getByText('Sin precio')).toBeInTheDocument();
    expect(screen.getAllByText('Borrador')).toHaveLength(2);
  });

  it('crea una prenda en borrador y pasa a su pantalla', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/productos/nueva');

    fireEvent.change(await screen.findByLabelText('Nombre'), { target: { value: 'Remera básica' } });
    fireEvent.change(screen.getByLabelText('Precio (en pesos)'), { target: { value: '19999.90' } });
    // Las categorías llegan después de mostrar el formulario.
    await screen.findByRole('option', { name: 'Buzos' });
    fireEvent.change(screen.getByLabelText('Categoría'), { target: { value: '2' } });
    fireEvent.click(screen.getByRole('button', { name: 'Crear borrador' }));

    expect(await screen.findByRole('heading', { name: 'Remera básica' })).toBeInTheDocument();
    // La pantalla de la prenda vuelve a cargar las categorías; cuando llegan, queda elegida la guardada.
    await screen.findByRole('option', { name: 'Buzos' });
    expect(screen.getByLabelText('Categoría')).toHaveValue('2');
    const alta = fetchFalso.llamadas.find((l) => l.metodo === 'POST');
    expect(alta.cuerpo).toEqual({ nombre: 'Remera básica', descripcion: '', categoriaId: 2, precio: 19999.9 });
  });

  it('los campos vacíos se envían como null y los errores se muestran junto al campo', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/productos/nueva');

    fireEvent.change(await screen.findByLabelText('Nombre'), { target: { value: '   ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Crear borrador' }));

    expect(await screen.findByText('Completá este dato.')).toBeInTheDocument();
    expect(screen.getByLabelText('Nombre')).toHaveAttribute('aria-invalid', 'true');
    const alta = fetchFalso.llamadas.find((l) => l.metodo === 'POST');
    expect(alta.cuerpo).toMatchObject({ categoriaId: null, precio: null });
  });

  it('modifica una prenda existente y confirma que se guardó', async () => {
    vi.stubGlobal('fetch', backendFalso([
      { id: 7, nombre: 'Remera', descripcion: null, categoria: CATEGORIAS[0], precio: 100, estado: 'BORRADOR',
        variantes: [], fotos: [], requisitosFaltantes: [] },
    ]));
    mostrar('/admin/productos/7');

    const nombre = await screen.findByLabelText('Nombre');
    expect(nombre).toHaveValue('Remera');
    expect(screen.getByLabelText('Precio (en pesos)')).toHaveValue(100);
    fireEvent.change(nombre, { target: { value: 'Remera oversize' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));

    expect(await screen.findByText('Cambios guardados.')).toHaveAttribute('role', 'status');
    expect(screen.getByRole('heading', { name: 'Remera oversize' })).toBeInTheDocument();
  });

  it('informa si la prenda no existe', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/productos/999');

    expect(await screen.findByRole('alert')).toHaveTextContent('La prenda no existe.');
  });
});
