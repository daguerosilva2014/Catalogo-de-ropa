import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

const CORREO = 'admin@ejemplo.com';
const CONTRASENA = 'Clave123!';

/**
 * Backend falso con el mismo comportamiento que el real: recuerda si hay sesión, responde 401 sin ella
 * y rechaza credenciales incorrectas con un ProblemDetail.
 */
function backendFalso({ conSesion = false } = {}) {
  let sesionIniciada = conSesion;
  return vi.fn(async (ruta, opciones = {}) => {
    const metodo = opciones.method ?? 'GET';
    if (ruta === '/api/acceso/sesion') {
      document.cookie = 'XSRF-TOKEN=token';
      return sesionIniciada ? json(200, { correo: CORREO }) : new Response(null, { status: 401 });
    }
    if (ruta === '/api/acceso/login' && metodo === 'POST') {
      const { correo, contrasena } = JSON.parse(opciones.body);
      if (correo === CORREO && contrasena === CONTRASENA) {
        sesionIniciada = true;
        return new Response(null, { status: 204 });
      }
      return json(401, { title: 'No se pudo iniciar sesión', detail: 'Correo o contraseña incorrectos.' });
    }
    if (ruta === '/api/acceso/logout' && metodo === 'POST') {
      sesionIniciada = false;
      return new Response(null, { status: 204 });
    }
    return new Response(null, { status: 404 });
  });
}

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/problem+json' } });
}

function mostrar(ruta) {
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <Rutas />
    </MemoryRouter>,
  );
}

function completarLogin(correo, contrasena) {
  fireEvent.change(screen.getByLabelText('Correo'), { target: { value: correo } });
  fireEvent.change(screen.getByLabelText('Contraseña'), { target: { value: contrasena } });
  fireEvent.click(screen.getByRole('button', { name: 'Ingresar' }));
}

beforeEach(() => {
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('acceso al panel', () => {
  it('sin sesión, entrar al panel lleva a la pantalla de acceso', async () => {
    vi.stubGlobal('fetch', backendFalso());

    mostrar('/admin');

    expect(await screen.findByRole('heading', { name: 'Acceso al panel' })).toBeInTheDocument();
    expect(screen.queryByRole('heading', { name: 'Panel de administración' })).not.toBeInTheDocument();
  });

  it('con sesión, el panel se muestra directamente', async () => {
    vi.stubGlobal('fetch', backendFalso({ conSesion: true }));

    mostrar('/admin');

    expect(await screen.findByText(`Sesión iniciada como ${CORREO}.`)).toBeInTheDocument();
  });

  it('con credenciales incorrectas muestra el mensaje del servidor y sigue en el acceso', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin/login');
    await screen.findByLabelText('Correo');

    completarLogin(CORREO, 'Incorrecta1!');

    expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos.');
    expect(screen.getByRole('button', { name: 'Ingresar' })).toBeEnabled();
  });

  it('si el servidor no responde, lo informa', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));
    mostrar('/admin/login');
    await screen.findByLabelText('Correo');

    completarLogin(CORREO, CONTRASENA);

    expect(await screen.findByRole('alert')).toHaveTextContent('No se pudo conectar con el servidor.');
  });

  it('al ingresar vuelve al panel, y al cerrar sesión regresa al acceso', async () => {
    vi.stubGlobal('fetch', backendFalso());
    mostrar('/admin');
    await screen.findByLabelText('Correo');

    completarLogin(CORREO, CONTRASENA);
    expect(await screen.findByText(`Sesión iniciada como ${CORREO}.`)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }));
    expect(await screen.findByRole('heading', { name: 'Acceso al panel' })).toBeInTheDocument();
  });
});
