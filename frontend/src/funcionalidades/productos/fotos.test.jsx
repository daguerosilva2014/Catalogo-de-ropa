import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/** Backend falso de una prenda (id 1) con una variante negra. Responde con el error indicado al cargar. */
function backendFalso({ fotosIniciales = [], errorAlCargar = null, errorAlEliminar = null } = {}) {
  let fotos = [...fotosIniciales];
  let siguienteId = 100;

  const fetchFalso = vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/categorias') return json(200, []);
    if (ruta.includes('/movimientos')) return json(200, { movimientos: [], pagina: 0, totalPaginas: 0 });
    if (ruta === '/api/admin/productos/1') {
      return json(200, {
        id: 1, nombre: 'Remera', descripcion: null, categoria: null, precio: null, estado: 'BORRADOR',
        variantes: [{ id: 1, talle: 'M', color: 'Negro', stock: 2 }],
        fotos,
        requisitosFaltantes: [],
      });
    }
    if (ruta === '/api/admin/productos/1/fotos') {
      if (errorAlCargar) return json(errorAlCargar.status, { detail: errorAlCargar.detail });
      const color = opciones.body.get('color');
      const nueva = { id: siguienteId, color, url: `/imagenes/foto-${siguienteId}.jpg` };
      siguienteId++;
      fotos = [...fotos, nueva];
      return json(201, nueva);
    }
    if (ruta.startsWith('/api/admin/fotos/') && metodo === 'DELETE') {
      if (errorAlEliminar) return json(409, { detail: errorAlEliminar });
      const id = Number(ruta.split('/').pop());
      fotos = fotos.filter((f) => f.id !== id);
      return new Response(null, { status: 204 });
    }
    return new Response(null, { status: 404 });
  });
  return fetchFalso;
}

function mostrar() {
  render(
    <MemoryRouter initialEntries={['/admin/productos/1']}>
      <Rutas />
    </MemoryRouter>,
  );
}

function imagen(nombre, tipo = 'image/jpeg', tamano = 1000) {
  const archivo = new File(['x'], nombre, { type: tipo });
  // jsdom no permite crear un File de varios MB sin ocupar esa memoria, así que se informa el tamaño.
  Object.defineProperty(archivo, 'size', { value: tamano });
  return archivo;
}

async function cargarFoto(color, archivo) {
  fireEvent.change(await screen.findByLabelText('Color de la foto'), { target: { value: color } });
  fireEvent.change(screen.getByLabelText(/^Archivo/), { target: { files: [archivo] } });
  fireEvent.click(screen.getByRole('button', { name: 'Cargar foto' }));
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('fotos de una prenda', () => {
  it('carga una foto con su color y la muestra agrupada por color', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar();
    expect(await screen.findByText('Todavía no tiene fotos.')).toBeInTheDocument();

    await cargarFoto('Negro', imagen('remera.jpg'));

    const galeria = await screen.findByRole('list', { name: 'Fotos de color Negro' });
    expect(within(galeria).getByRole('img', { name: 'Foto 1 de color Negro' }))
      .toHaveAttribute('src', '/imagenes/foto-100.jpg');
    const [, opciones] = fetchFalso.mock.calls.find(([ruta]) => ruta === '/api/admin/productos/1/fotos');
    expect(opciones.body.get('archivo').name).toBe('remera.jpg');
    expect(opciones.headers['Content-Type']).toBeUndefined();
  });

  it('no envía archivos de otro tipo ni de más de 5 MB', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar();

    await cargarFoto('Negro', imagen('animacion.gif', 'image/gif'));
    expect(await screen.findByText('La foto debe ser una imagen JPEG, PNG o WebP.')).toBeInTheDocument();

    await cargarFoto('Negro', imagen('grande.jpg', 'image/jpeg', 5 * 1024 * 1024 + 1));
    expect(await screen.findByText('El archivo pesa más de 5 MB.')).toBeInTheDocument();

    expect(fetchFalso.mock.calls.some(([ruta]) => ruta.endsWith('/fotos'))).toBe(false);
  });

  it('si el servidor rechaza la foto, muestra el motivo y no la presenta como cargada', async () => {
    vi.stubGlobal('fetch', backendFalso({
      errorAlCargar: { status: 415, detail: 'La foto debe ser una imagen JPEG, PNG o WebP.' },
    }));
    mostrar();

    await cargarFoto('Negro', imagen('falsa.jpg'));

    expect(await screen.findByRole('alert')).toHaveTextContent('La foto debe ser una imagen JPEG, PNG o WebP.');
    expect(screen.queryByRole('img')).not.toBeInTheDocument();
  });

  it('elimina una foto después de confirmar', async () => {
    vi.stubGlobal('fetch', backendFalso({
      fotosIniciales: [{ id: 5, color: 'Negro', url: '/imagenes/a.jpg' }, { id: 6, color: 'Negro', url: '/imagenes/b.jpg' }],
    }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar foto 1 de color negro' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar' }));

    await waitFor(() => expect(screen.getAllByRole('img')).toHaveLength(1));
    expect(screen.getByRole('img')).toHaveAttribute('src', '/imagenes/b.jpg');
  });

  it('si no se puede eliminar, muestra el motivo debajo de las fotos del color y la foto sigue', async () => {
    const motivo = 'No se puede hacer este cambio porque la prenda está publicada y quedaría incompleta.';
    vi.stubGlobal('fetch', backendFalso({
      fotosIniciales: [{ id: 5, color: 'Negro', url: '/imagenes/a.jpg' }],
      errorAlEliminar: motivo,
    }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Eliminar foto 1 de color negro' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar' }));

    expect(await screen.findByRole('alert')).toHaveTextContent(motivo);
    expect(screen.getByRole('img', { name: 'Foto 1 de color Negro' })).toBeInTheDocument();
    // El mensaje no queda dentro de la miniatura.
    expect(within(screen.getByRole('list', { name: 'Fotos de color Negro' })).queryByRole('alert')).toBeNull();
  });
});
