import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/**
 * Backend falso con las mismas reglas que el real: nombres sin espacios sobrantes, únicos sin distinguir
 * mayúsculas y obligatorios. La sesión está siempre iniciada.
 */
function backendFalso(iniciales = []) {
  let categorias = [...iniciales];
  let siguienteId = 100;
  const repetido = (nombre, id) => categorias.some(
    (c) => c.id !== id && c.nombre.toLowerCase() === nombre.toLowerCase());

  return vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    if (ruta === '/api/acceso/sesion') {
      return json(200, { correo: 'admin@ejemplo.com' });
    }
    if (ruta === '/api/admin/categorias' && metodo === 'GET') {
      return json(200, [...categorias].sort((a, b) => a.nombre.localeCompare(b.nombre)));
    }
    const id = Number(ruta.split('/').pop());
    const nombre = opciones.body ? JSON.parse(opciones.body).nombre.trim() : null;
    if ((metodo === 'POST' || metodo === 'PUT') && !nombre) {
      return json(400, { detail: 'Revisá los datos ingresados.', campos: { nombre: 'Completá este dato.' } });
    }
    if ((metodo === 'POST' || metodo === 'PUT') && repetido(nombre, id)) {
      return json(409, { detail: `Ya existe una categoría llamada «${nombre}».` });
    }
    if (metodo === 'POST') {
      const nueva = { id: siguienteId++, nombre };
      categorias.push(nueva);
      return json(201, nueva);
    }
    if (metodo === 'PUT') {
      categorias = categorias.map((c) => (c.id === id ? { ...c, nombre } : c));
      return json(200, { id, nombre });
    }
    if (metodo === 'DELETE') {
      categorias = categorias.filter((c) => c.id !== id);
      return new Response(null, { status: 204 });
    }
    return new Response(null, { status: 404 });
  });
}

function mostrar() {
  render(
    <MemoryRouter initialEntries={['/admin/categorias']}>
      <Rutas />
    </MemoryRouter>,
  );
}

function filaDe(nombre) {
  return screen.getByText(nombre).closest('li');
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('pantalla de categorías', () => {
  it('lista las categorías existentes y avisa cuando no hay ninguna', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, nombre: 'Remeras' }, { id: 2, nombre: 'Buzos' }]));
    mostrar();

    const items = await screen.findAllByRole('listitem');
    expect(items.map((item) => within(item).getByText(/Remeras|Buzos/).textContent)).toEqual(['Buzos', 'Remeras']);
  });

  it('muestra un aviso si todavía no hay categorías', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();

    expect(await screen.findByText('Todavía no hay categorías.')).toBeInTheDocument();
  });

  it('agrega una categoría y limpia el formulario', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();

    fireEvent.change(await screen.findByLabelText('Nueva categoría'), { target: { value: 'Camperas' } });
    fireEvent.click(screen.getByRole('button', { name: 'Agregar' }));

    expect(await screen.findByText('Camperas')).toBeInTheDocument();
    expect(screen.getByLabelText('Nueva categoría')).toHaveValue('');
  });

  it('muestra el error del campo y el de un nombre repetido', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, nombre: 'Remeras' }]));
    mostrar();
    const campo = await screen.findByLabelText('Nueva categoría');

    // Solo espacios: el navegador lo acepta como "completo", pero el backend lo rechaza.
    fireEvent.change(campo, { target: { value: '   ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Agregar' }));
    expect(await screen.findByText('Completá este dato.')).toBeInTheDocument();
    expect(campo).toHaveAttribute('aria-invalid', 'true');

    fireEvent.change(campo, { target: { value: 'remeras' } });
    fireEvent.click(screen.getByRole('button', { name: 'Agregar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Ya existe una categoría llamada «remeras».');
  });

  it('renombra una categoría', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, nombre: 'remeras' }]));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Renombrar remeras' }));
    fireEvent.change(screen.getByLabelText('Nuevo nombre de «remeras»'), { target: { value: 'Remeras' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText('Remeras')).toBeInTheDocument();
    expect(screen.queryByText('remeras')).not.toBeInTheDocument();
  });

  it('pide confirmación antes de eliminar, y cancelar no elimina', async () => {
    vi.stubGlobal('fetch', backendFalso([{ id: 1, nombre: 'Remeras' }, { id: 2, nombre: 'Buzos' }]));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar Remeras' }));
    expect(screen.getByText('¿Eliminar «Remeras»?')).toBeInTheDocument();
    fireEvent.click(within(filaDe('¿Eliminar «Remeras»?')).getByRole('button', { name: 'Cancelar' }));
    expect(screen.getByText('Remeras')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Eliminar Remeras' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar eliminación' }));

    expect(await screen.findByRole('button', { name: 'Eliminar Buzos' })).toBeInTheDocument();
    await vi.waitFor(() => expect(screen.queryByText('Remeras')).not.toBeInTheDocument());
  });

  it('se llega desde el menú del panel', async () => {
    vi.stubGlobal('fetch', backendFalso());
    render(
      <MemoryRouter initialEntries={['/admin']}>
        <Rutas />
      </MemoryRouter>,
    );

    fireEvent.click(await screen.findByRole('link', { name: 'Categorías' }));

    expect(await screen.findByRole('heading', { name: 'Categorías' })).toBeInTheDocument();
  });
});
