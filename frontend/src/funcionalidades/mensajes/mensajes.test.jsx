import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

const ORIGINAL = 'Hola, soy {nombre}.\n{productos}\nTotal estimado: {total}';
const MARCADORES = [
  { nombre: 'nombre', descripcion: 'Nombre del cliente', obligatorio: false },
  { nombre: 'productos', descripcion: 'Las prendas del carrito, una por línea', obligatorio: true },
  { nombre: 'total', descripcion: 'Total estimado', obligatorio: true },
];

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

/** Backend falso con las reglas principales del real: marcadores obligatorios y texto sin espacios sobrantes. */
function backendFalso() {
  let guardado = null;
  const respuesta = () => {
    const texto = guardado ?? ORIGINAL;
    const ejemplo = texto.replaceAll('{nombre}', 'Ana Pérez').replaceAll('{productos}', '- Remera')
      .replaceAll('{total}', '$ 100,00');
    return { texto, modificado: guardado !== null, marcadores: MARCADORES, ejemplo };
  };

  return vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    if (ruta === '/api/acceso/sesion') {
      return json(200, { correo: 'admin@ejemplo.com' });
    }
    if (ruta !== '/api/admin/mensajes/consulta-compra') {
      return new Response(null, { status: 404 });
    }
    if (metodo === 'PUT') {
      const texto = JSON.parse(opciones.body).texto.trim();
      if (!texto.includes('{total}')) {
        return json(400, { detail: 'Revisá los datos ingresados.', campos: { texto: 'Falta el marcador {total}.' } });
      }
      guardado = texto;
    }
    if (metodo === 'DELETE') {
      guardado = null;
    }
    return json(200, respuesta());
  });
}

function mostrar() {
  render(
    <MemoryRouter initialEntries={['/admin/mensajes']}>
      <Rutas />
    </MemoryRouter>,
  );
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=token-csrf';
  vi.stubGlobal('fetch', backendFalso());
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('pantalla de mensajes', () => {
  it('muestra el texto vigente, los marcadores y la vista previa, sin ofrecer restaurar el original', async () => {
    mostrar();

    expect(await screen.findByLabelText('Texto del mensaje')).toHaveValue(ORIGINAL);
    expect(screen.getByText('{productos}').closest('li')).toHaveTextContent('(obligatorio)');
    expect(screen.getByText(/Hola, soy Ana Pérez\./)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Volver al texto original' })).not.toBeInTheDocument();
  });

  it('guarda el texto nuevo y actualiza la vista previa', async () => {
    mostrar();

    fireEvent.change(await screen.findByLabelText('Texto del mensaje'),
      { target: { value: '  ¡Buenas! Soy {nombre}. {productos} {total}  ' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText('Mensaje guardado.')).toBeInTheDocument();
    expect(screen.getByLabelText('Texto del mensaje')).toHaveValue('¡Buenas! Soy {nombre}. {productos} {total}');
    expect(screen.getByText('¡Buenas! Soy Ana Pérez. - Remera $ 100,00')).toBeInTheDocument();
  });

  it('muestra junto al texto el error de validación y conserva lo escrito', async () => {
    mostrar();
    const campo = await screen.findByLabelText('Texto del mensaje');

    fireEvent.change(campo, { target: { value: 'Hola {productos}' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(await screen.findByText('Falta el marcador {total}.')).toBeInTheDocument();
    expect(campo).toHaveAttribute('aria-invalid', 'true');
    expect(campo).toHaveValue('Hola {productos}');
  });

  it('vuelve al texto original después de confirmar', async () => {
    mostrar();
    fireEvent.change(await screen.findByLabelText('Texto del mensaje'), { target: { value: '{productos} {total}' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    fireEvent.click(await screen.findByRole('button', { name: 'Volver al texto original' }));
    // Cancelar no cambia nada.
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar' }));
    expect(screen.getByLabelText('Texto del mensaje')).toHaveValue('{productos} {total}');

    fireEvent.click(screen.getByRole('button', { name: 'Volver al texto original' }));
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar' }));

    expect(await screen.findByText('Se restauró el texto original.')).toBeInTheDocument();
    expect(screen.getByLabelText('Texto del mensaje')).toHaveValue(ORIGINAL);
    expect(screen.queryByRole('button', { name: 'Volver al texto original' })).not.toBeInTheDocument();
  });
});
