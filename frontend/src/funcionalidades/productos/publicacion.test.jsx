import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/** Backend falso de una prenda (id 1) con el estado y los requisitos indicados. */
function backendFalso({ estado = 'BORRADOR', requisitosFaltantes = [], errorAlPublicar = null } = {}) {
  let prenda = {
    id: 1, nombre: 'Remera', descripcion: 'Algodón', categoria: null, precio: 1000, estado,
    variantes: [], fotos: [], requisitosFaltantes,
  };
  return vi.fn(async (ruta) => {
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/categorias') return json(200, []);
    if (ruta.includes('/movimientos')) return json(200, { movimientos: [], pagina: 0, totalPaginas: 0 });
    if (ruta === '/api/admin/productos/1') return json(200, prenda);
    if (ruta === '/api/admin/productos/1/publicar') {
      if (errorAlPublicar) return json(errorAlPublicar.status, errorAlPublicar.cuerpo);
      prenda = { ...prenda, estado: 'PUBLICADO' };
      return json(200, prenda);
    }
    if (ruta === '/api/admin/productos/1/despublicar') {
      prenda = { ...prenda, estado: 'DESPUBLICADO' };
      return json(200, prenda);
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

function seccion() {
  return screen.getByRole('region', { name: 'Publicación' });
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('publicación de una prenda', () => {
  it('muestra lo que falta y no permite publicar hasta completarlo', async () => {
    vi.stubGlobal('fetch', backendFalso({
      requisitosFaltantes: ['Falta la categoría.', 'Falta una foto del color Negro.'],
    }));
    mostrar();

    const lista = await screen.findByRole('list', { name: 'Requisitos que faltan para publicar' });
    expect(within(lista).getAllByRole('listitem').map((item) => item.textContent))
      .toEqual(['Falta la categoría.', 'Falta una foto del color Negro.']);
    expect(within(seccion()).getByRole('button', { name: 'Publicar' })).toBeDisabled();
  });

  it('publica una prenda completa y después permite despublicarla', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Publicar' }));

    expect(await screen.findByText('Publicada')).toBeInTheDocument();
    fireEvent.click(within(seccion()).getByRole('button', { name: 'Despublicar' }));
    expect(await screen.findByText('Despublicada')).toBeInTheDocument();
    expect(within(seccion()).getByRole('button', { name: 'Publicar' })).toBeEnabled();
  });

  it('si el servidor rechaza la publicación, muestra la lista de lo que falta', async () => {
    // Por ejemplo, si otra pestaña eliminó una foto después de cargar esta pantalla.
    vi.stubGlobal('fetch', backendFalso({
      errorAlPublicar: { status: 422, cuerpo: {
        detail: 'Para publicar la prenda falta completar algunos datos.',
        errores: ['Falta una foto del color Negro.'],
      } },
    }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Publicar' }));

    expect(await within(seccion()).findByRole('alert')).toHaveTextContent('Falta una foto del color Negro.');
    expect(screen.getByText('Borrador')).toBeInTheDocument();
  });
});
