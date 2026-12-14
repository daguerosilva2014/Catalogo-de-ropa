import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

const REMERA = {
  id: 1, nombre: 'Remera', precio: 20000, estado: 'PUBLICADO', categoria: null, fotos: [], requisitosFaltantes: [],
  variantes: [
    { id: 10, talle: 'M', color: 'Negro', stock: 3 },
    { id: 11, talle: 'S', color: 'Blanco', stock: 0 },
  ],
};

const VENTA = {
  id: 7, compradorNombre: 'Ana Pérez', compradorTelefono: '+5491123456789', canal: 'INSTAGRAM',
  estado: 'CONFIRMADA', fecha: '2026-12-14T15:30:00Z', fechaAnulacion: null, total: 40000,
  items: [{ id: 70, varianteId: 10, prenda: 'Remera', talle: 'M', color: 'Negro', cantidad: 2,
    precioUnitario: 20000, subtotal: 40000, devueltas: 0, disponiblesParaDevolver: 2 }],
  devoluciones: [],
};

const VENTA_ANULADA = {
  ...VENTA,
  id: 8,
  estado: 'ANULADA',
  fechaAnulacion: '2026-12-15T11:00:00Z',
  items: [{ ...VENTA.items[0], disponiblesParaDevolver: 0 }],
};

const VENTA_CON_DEVOLUCION = {
  ...VENTA,
  items: [{ ...VENTA.items[0], devueltas: 1, disponiblesParaDevolver: 1 }],
  devoluciones: [{ id: 1, fecha: '2026-12-15T10:00:00Z', motivo: 'No le quedó bien',
    items: [{ itemVentaId: 70, cantidad: 1 }] }],
};

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/** Backend falso: responde la prenda y la venta; respuestaVenta decide qué devuelve el POST /ventas. */
function backendFalso(respuestaVenta = () => json(201, VENTA),
  respuestaDevolucion = () => json(201, VENTA_CON_DEVOLUCION)) {
  const llamadas = [];
  const fetchFalso = vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    const cuerpo = opciones.body ? JSON.parse(opciones.body) : null;
    llamadas.push({ ruta, metodo, cuerpo });
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/productos') return json(200, [REMERA]);
    if (ruta === '/api/admin/productos/1') return json(200, REMERA);
    if (ruta === '/api/admin/ventas' && metodo === 'POST') return respuestaVenta(cuerpo);
    if (ruta === '/api/admin/ventas/7') return json(200, VENTA);
    if (ruta === '/api/admin/ventas/7/devoluciones') return respuestaDevolucion(cuerpo);
    if (ruta === '/api/admin/ventas/7/anulacion') return json(200, { ...VENTA_ANULADA, id: 7 });
    if (ruta === '/api/admin/ventas/8') return json(200, VENTA_ANULADA);
    if (ruta.startsWith('/api/admin/ventas?')) {
      const buscar = new URL(ruta, 'http://local').searchParams.get('buscar');
      const ventas = !buscar || 'ana pérez'.includes(buscar.toLowerCase()) ? [VENTA, VENTA_ANULADA] : [];
      return json(200, { ventas, pagina: 0, totalPaginas: ventas.length ? 1 : 0 });
    }
    return json(404, { detail: 'La venta no existe.' });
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

async function agregarNegroM(cantidad) {
  // Las prendas llegan después de mostrar el formulario.
  await screen.findByRole('option', { name: 'Remera' });
  fireEvent.change(screen.getByLabelText('Prenda'), { target: { value: '1' } });
  await screen.findByRole('option', { name: 'Negro M (3 disponibles)' });
  fireEvent.change(screen.getByLabelText('Color y talle'), { target: { value: '10' } });
  fireEvent.change(screen.getByLabelText('Cantidad'), { target: { value: String(cantidad) } });
  fireEvent.click(screen.getByRole('button', { name: 'Agregar' }));
}

function completarComprador() {
  fireEvent.change(screen.getByLabelText('Nombre'), { target: { value: 'Ana Pérez' } });
  fireEvent.change(screen.getByLabelText('Teléfono'), { target: { value: '11 2345 6789' } });
  fireEvent.change(screen.getByLabelText('Canal'), { target: { value: 'INSTAGRAM' } });
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('nueva venta', () => {
  it('no permite elegir una variante sin stock', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas/nueva');

    await screen.findByRole('option', { name: 'Remera' });
    fireEvent.change(screen.getByLabelText('Prenda'), { target: { value: '1' } });

    expect(await screen.findByRole('option', { name: 'Blanco S (sin stock)' })).toBeDisabled();
  });

  it('suma la cantidad si se agrega dos veces la misma variante y muestra el total', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas/nueva');

    await agregarNegroM(1);
    await agregarNegroM(1);

    const filas = within(screen.getByRole('table')).getAllByRole('row');
    expect(filas).toHaveLength(2);
    expect(filas[1]).toHaveTextContent('Remera');
    expect(filas[1]).toHaveTextContent('Negro M');
    expect(filas[1]).toHaveTextContent('2');
    // Intl separa el símbolo con un espacio especial (no separable); se normaliza para comparar.
    expect(screen.getByText(/^Total:/).textContent.replace(/\s/g, ' ')).toBe('Total: $ 40.000,00');
  });

  it('confirma la venta y pasa a su detalle', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/ventas/nueva');

    await agregarNegroM(2);
    completarComprador();
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar venta' }));

    expect(await screen.findByRole('heading', { name: 'Venta n.º 7' })).toBeInTheDocument();
    expect(screen.getByText('Instagram')).toBeInTheDocument();
    const alta = fetchFalso.llamadas.find((l) => l.metodo === 'POST');
    expect(alta.cuerpo).toEqual({
      compradorNombre: 'Ana Pérez', compradorTelefono: '11 2345 6789', canal: 'INSTAGRAM',
      items: [{ varianteId: 10, cantidad: 2 }],
    });
  });

  it('muestra los problemas de stock que informa el backend y conserva lo cargado', async () => {
    vi.stubGlobal('fetch', backendFalso(() => json(409, {
      detail: 'No se registró la venta: revisá las prendas indicadas.',
      errores: ['Remera Negro talle M: hay 1 unidad disponible y se quieren vender 2.'],
    })));
    mostrar('/admin/ventas/nueva');

    await agregarNegroM(2);
    completarComprador();
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar venta' }));

    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('No se registró la venta');
    expect(alerta).toHaveTextContent('Remera Negro talle M: hay 1 unidad disponible y se quieren vender 2.');
    expect(screen.getByRole('button', { name: 'Confirmar venta' })).toBeEnabled();
    expect(screen.getByLabelText('Nombre')).toHaveValue('Ana Pérez');
  });

  it('muestra junto al campo los errores de validación', async () => {
    vi.stubGlobal('fetch', backendFalso(() => json(400, {
      detail: 'Revisá los datos ingresados.',
      campos: { compradorTelefono: 'Ingresá el código de área y el número, sin el 15.' },
    })));
    mostrar('/admin/ventas/nueva');

    await agregarNegroM(1);
    completarComprador();
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar venta' }));

    expect(await screen.findByText('Ingresá el código de área y el número, sin el 15.')).toBeInTheDocument();
    expect(screen.getByLabelText('Teléfono')).toHaveAttribute('aria-invalid', 'true');
  });

  it('no se puede confirmar una venta sin prendas', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas/nueva');

    await screen.findByRole('option', { name: 'Remera' });
    expect(screen.getByRole('button', { name: 'Confirmar venta' })).toBeDisabled();
  });
});

describe('detalle de una venta', () => {
  it('registra una devolución solo con las prendas indicadas y muestra la venta actualizada', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/ventas/7');

    fireEvent.click(await screen.findByRole('button', { name: 'Registrar devolución' }));
    fireEvent.change(screen.getByLabelText('Remera Negro M (se pueden devolver 2)'), { target: { value: '1' } });
    fireEvent.change(screen.getByLabelText('Motivo (opcional)'), { target: { value: 'No le quedó bien' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar devolución' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Devolución registrada.');
    expect(screen.getByText('No le quedó bien')).toBeInTheDocument();
    expect(screen.getByText(/1 × Remera Negro M/)).toBeInTheDocument();
    const devolucion = fetchFalso.llamadas.find((l) => l.ruta.endsWith('/devoluciones'));
    expect(devolucion.cuerpo).toEqual({ motivo: 'No le quedó bien', items: [{ itemVentaId: 70, cantidad: 1 }] });
  });

  it('anula la venta con las unidades elegidas y ya no ofrece acciones', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/ventas/7');

    fireEvent.click(await screen.findByRole('button', { name: 'Anular venta' }));
    // Se propone reponer todo lo que no se devolvió; acá se elige reponer 1 de 2.
    const cantidad = screen.getByLabelText(/Unidades de Remera Negro M que vuelven al stock/);
    expect(cantidad).toHaveValue(2);
    fireEvent.change(cantidad, { target: { value: '1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar anulación' }));

    expect(await screen.findByRole('status')).toHaveTextContent('Venta anulada.');
    expect(screen.getByText('Anulada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Registrar devolución' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Anular venta' })).not.toBeInTheDocument();
    const anulacion = fetchFalso.llamadas.find((l) => l.ruta.endsWith('/anulacion'));
    expect(anulacion.cuerpo).toEqual({ items: [{ itemVentaId: 70, cantidadAReponer: 1 }] });
  });

  it('una venta anulada se muestra marcada y sin acciones', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas/8');

    expect(await screen.findByText('Anulada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Anular venta' })).not.toBeInTheDocument();
  });

  it('pide al menos una cantidad antes de enviar', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/ventas/7');

    fireEvent.click(await screen.findByRole('button', { name: 'Registrar devolución' }));
    fireEvent.click(screen.getByRole('button', { name: 'Registrar devolución' }));

    expect(screen.getByRole('alert')).toHaveTextContent('Indicá cuántas unidades se devuelven');
    expect(fetchFalso.llamadas.some((l) => l.ruta.endsWith('/devoluciones'))).toBe(false);
  });

  it('muestra los problemas que informa el backend', async () => {
    vi.stubGlobal('fetch', backendFalso(undefined, () => json(409, {
      detail: 'No se registró la devolución: revisá las cantidades.',
      errores: ['Remera Negro talle M: se pueden devolver 0 unidades y se indicaron 1.'],
    })));
    mostrar('/admin/ventas/7');

    fireEvent.click(await screen.findByRole('button', { name: 'Registrar devolución' }));
    fireEvent.change(screen.getByLabelText('Remera Negro M (se pueden devolver 2)'), { target: { value: '1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar devolución' }));

    const alerta = await screen.findByRole('alert');
    expect(alerta).toHaveTextContent('No se registró la devolución');
    expect(alerta).toHaveTextContent('se pueden devolver 0 unidades');
  });

  it('informa si la venta no existe', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas/999');

    expect(await screen.findByRole('alert')).toHaveTextContent('La venta no existe.');
  });
});

describe('lista de ventas', () => {
  it('muestra las ventas con enlace a su detalle', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/ventas');

    expect(await screen.findByRole('link', { name: 'N.º 7' })).toHaveAttribute('href', '/admin/ventas/7');
    const fila = screen.getAllByRole('row')[1];
    expect(fila).toHaveTextContent('Ana Pérez');
    expect(fila).toHaveTextContent('+5491123456789');
    expect(fila).toHaveTextContent('Instagram');
    expect(screen.getAllByRole('row')[2]).toHaveTextContent('Anulada');
  });

  it('busca al enviar el texto e informa si no hay coincidencias', async () => {
    const fetchFalso = backendFalso();
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/ventas');

    await screen.findByRole('link', { name: 'N.º 7' });
    fireEvent.change(screen.getByLabelText('Buscar por nombre o teléfono del comprador'),
      { target: { value: ' Bruno ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Buscar' }));

    expect(await screen.findByText('No hay ventas que coincidan con la búsqueda.')).toBeInTheDocument();
    expect(fetchFalso.llamadas.at(-1).ruta).toBe('/api/admin/ventas?pagina=0&buscar=Bruno');
  });
});
