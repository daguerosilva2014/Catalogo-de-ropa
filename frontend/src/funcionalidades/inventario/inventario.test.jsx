import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/**
 * Backend falso de una prenda (id 1) con una variante Negro M. Registra ingresos y ajustes como el real
 * (el ajuste exige motivo y rechaza no cambiar nada) y pagina el historial de a 2 movimientos.
 */
function backendFalso({ stock = 5, movimientosPrevios = [] } = {}) {
  const variante = { id: 10, talle: 'M', color: 'Negro', stock };
  const movimientos = [...movimientosPrevios];
  let siguienteId = 1000;
  const registrar = (tipo, cambio, motivo = null) => {
    variante.stock += cambio;
    const movimiento = { id: siguienteId++, varianteId: 10, talle: 'M', color: 'Negro', tipo, cambio,
      stockResultante: variante.stock, motivo, fecha: '2026-12-04T15:30:00Z' };
    movimientos.unshift(movimiento);
    return json(201, movimiento);
  };

  return vi.fn(async (ruta, opciones = {}) => {
    const cuerpo = opciones.body ? JSON.parse(opciones.body) : null;
    if (ruta === '/api/acceso/sesion') return json(200, { correo: 'admin@ejemplo.com' });
    if (ruta === '/api/admin/categorias') return json(200, []);
    if (ruta === '/api/admin/productos/1') {
      return json(200, { id: 1, nombre: 'Remera', descripcion: null, categoria: null, precio: null,
        estado: 'BORRADOR', variantes: [{ ...variante }], fotos: [], requisitosFaltantes: [] });
    }
    if (ruta.startsWith('/api/admin/productos/1/movimientos')) {
      const pagina = Number(new URL(ruta, 'http://x').searchParams.get('pagina'));
      return json(200, { movimientos: movimientos.slice(pagina * 2, pagina * 2 + 2), pagina,
        totalPaginas: Math.ceil(movimientos.length / 2) });
    }
    if (ruta === '/api/admin/variantes/10/ingresos') return registrar('INGRESO', cuerpo.cantidad);
    if (ruta === '/api/admin/variantes/10/ajustes') {
      if (!cuerpo.motivo.trim()) {
        return json(400, { detail: 'Revisá los datos ingresados.', campos: { motivo: 'Completá este dato.' } });
      }
      if (cuerpo.cantidadFinal === variante.stock) {
        return json(409, { detail: `El stock ya es ${variante.stock}: el ajuste no cambiaría nada.` });
      }
      return registrar('AJUSTE', cuerpo.cantidadFinal - variante.stock, cuerpo.motivo.trim());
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

function filaNegroM() {
  return within(screen.getByRole('table', { name: 'Variantes de color Negro' })).getByRole('rowheader', { name: 'M' })
    .closest('tr');
}

function tablaHistorial() {
  return screen.getByRole('table', { name: 'Movimientos de stock, del más reciente al más antiguo' });
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('stock de una variante', () => {
  it('registra un ingreso: actualiza el stock y aparece en el historial', async () => {
    vi.stubGlobal('fetch', backendFalso({ stock: 5 }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Registrar ingreso de Negro talle M' }));
    fireEvent.change(screen.getByLabelText('Unidades que ingresan'), { target: { value: '3' } });
    fireEvent.click(screen.getByRole('button', { name: 'Registrar ingreso' }));

    await vi.waitFor(() => expect(filaNegroM()).toHaveTextContent('8 u.'));
    const fila = await within(tablaHistorial()).findByRole('cell', { name: '+3' });
    expect(fila.closest('tr')).toHaveTextContent('Ingreso');
    expect(screen.queryByLabelText('Unidades que ingresan')).not.toBeInTheDocument();
  });

  it('un ajuste propone el stock actual, exige motivo y queda registrado con él', async () => {
    vi.stubGlobal('fetch', backendFalso({ stock: 5 }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Ajustar stock de Negro talle M' }));
    const cantidad = screen.getByLabelText('Stock real (cantidad contada)');
    expect(cantidad).toHaveValue(5);

    // El campo tiene "required", pero un motivo con solo espacios lo rechaza el servidor.
    fireEvent.change(cantidad, { target: { value: '2' } });
    fireEvent.change(screen.getByLabelText('Motivo'), { target: { value: '  ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar ajuste' }));
    expect(await screen.findByText('Completá este dato.')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Motivo'), { target: { value: 'Prenda dañada' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar ajuste' }));

    await vi.waitFor(() => expect(filaNegroM()).toHaveTextContent('2 u.'));
    const motivo = await within(tablaHistorial()).findByRole('cell', { name: 'Prenda dañada' });
    expect(motivo.closest('tr')).toHaveTextContent('Ajuste');
    expect(motivo.closest('tr')).toHaveTextContent('−3');
  });

  it('muestra por qué se rechaza un ajuste que no cambia nada', async () => {
    vi.stubGlobal('fetch', backendFalso({ stock: 5 }));
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Ajustar stock de Negro talle M' }));
    fireEvent.change(screen.getByLabelText('Motivo'), { target: { value: 'Conteo' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar ajuste' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('El stock ya es 5: el ajuste no cambiaría nada.');
  });

  it('cancelar cierra el formulario sin cambiar el stock', async () => {
    const fetchFalso = backendFalso({ stock: 5 });
    vi.stubGlobal('fetch', fetchFalso);
    mostrar();

    fireEvent.click(await screen.findByRole('button', { name: 'Registrar ingreso de Negro talle M' }));
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));

    expect(screen.queryByLabelText('Unidades que ingresan')).not.toBeInTheDocument();
    expect(fetchFalso.mock.calls.some(([ruta]) => ruta.includes('/ingresos'))).toBe(false);
  });
});

describe('historial de movimientos', () => {
  const previos = [
    { id: 3, varianteId: 10, talle: 'M', color: 'Negro', tipo: 'AJUSTE', cambio: -1, stockResultante: 5,
      motivo: 'Rotura', fecha: '2026-12-03T12:00:00Z' },
    { id: 2, varianteId: 10, talle: 'M', color: 'Negro', tipo: 'INGRESO', cambio: 2, stockResultante: 6,
      motivo: null, fecha: '2026-12-02T12:00:00Z' },
    { id: 1, varianteId: 10, talle: 'M', color: 'Negro', tipo: 'CARGA_INICIAL', cambio: 4, stockResultante: 4,
      motivo: null, fecha: '2026-12-01T12:00:00Z' },
  ];

  it('avisa cuando todavía no hay movimientos', async () => {
    vi.stubGlobal('fetch', backendFalso({ stock: 0 }));
    mostrar();

    expect(await screen.findByText('Todavía no hay movimientos de stock.')).toBeInTheDocument();
  });

  it('muestra los movimientos y permite recorrer las páginas', async () => {
    vi.stubGlobal('fetch', backendFalso({ stock: 5, movimientosPrevios: previos }));
    mostrar();

    expect(await screen.findByText('Página 1 de 2')).toBeInTheDocument();
    const filas = within(tablaHistorial()).getAllByRole('row').slice(1);
    expect(filas[0]).toHaveTextContent('Negro M');
    expect(filas[0]).toHaveTextContent('Ajuste');
    expect(filas[0]).toHaveTextContent('Rotura');
    expect(filas[1]).toHaveTextContent('+2');
    expect(filas[1]).toHaveTextContent('—');
    expect(screen.getByRole('button', { name: 'Más recientes' })).toBeDisabled();

    fireEvent.click(screen.getByRole('button', { name: 'Más antiguos' }));

    expect(await screen.findByText('Página 2 de 2')).toBeInTheDocument();
    expect(within(tablaHistorial()).getByText('Carga inicial')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Más antiguos' })).toBeDisabled();
  });
});
