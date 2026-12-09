import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

const MENSAJE_PEDIDO = 'Si el correo corresponde a una cuenta, recibirás un enlace en unos minutos. '
  + 'Si no llega, volvé a intentarlo.';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

function mostrar(ruta) {
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <Rutas />
    </MemoryRouter>,
  );
}

function completarContrasena(contrasena, repeticion = contrasena) {
  fireEvent.change(screen.getByLabelText('Contraseña nueva'), { target: { value: contrasena } });
  fireEvent.change(screen.getByLabelText('Repetir contraseña'), { target: { value: repeticion } });
  fireEvent.click(screen.getByRole('button', { name: 'Guardar contraseña' }));
}

beforeEach(() => {
  // Con la cookie presente, api.js no necesita consultar la sesión antes de cada POST.
  document.cookie = 'XSRF-TOKEN=token-csrf';
});

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = 'XSRF-TOKEN=; max-age=0';
});

describe('pedir un enlace de recuperación', () => {
  it('se llega desde la pantalla de acceso', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(null, { status: 401 })));
    mostrar('/admin/login');

    fireEvent.click(await screen.findByRole('link', { name: '¿Olvidaste tu contraseña?' }));

    expect(screen.getByRole('heading', { name: 'Recuperar contraseña' })).toBeInTheDocument();
  });

  it('envía el correo y muestra el mensaje del servidor', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(json(202, { mensaje: MENSAJE_PEDIDO }));
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/recuperar');

    fireEvent.change(screen.getByLabelText('Correo'), { target: { value: 'admin@ejemplo.com' } });
    fireEvent.click(screen.getByRole('button', { name: 'Enviar enlace' }));

    expect(await screen.findByRole('status')).toHaveTextContent(MENSAJE_PEDIDO);
    const [ruta, opciones] = fetchFalso.mock.calls[0];
    expect(ruta).toBe('/api/acceso/recuperacion');
    expect(JSON.parse(opciones.body)).toEqual({ correo: 'admin@ejemplo.com' });
  });

  it('muestra el aviso cuando se superó el límite de pedidos', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(429,
      { detail: 'Se superó la cantidad de intentos. Volvé a intentar en 60 minutos.' })));
    mostrar('/admin/recuperar');

    fireEvent.change(screen.getByLabelText('Correo'), { target: { value: 'admin@ejemplo.com' } });
    fireEvent.click(screen.getByRole('button', { name: 'Enviar enlace' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Volvé a intentar en 60 minutos.');
  });
});

describe('elegir la contraseña nueva', () => {
  it('sin token en el enlace, ofrece pedir uno nuevo', () => {
    mostrar('/admin/recuperar/nueva');

    expect(screen.getByRole('alert')).toHaveTextContent('El enlace no es válido. Pedí uno nuevo.');
    expect(screen.getByRole('link', { name: 'Pedir un enlace nuevo' })).toBeInTheDocument();
  });

  it('no envía una contraseña que no cumple la política ni una repetición distinta', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/recuperar/nueva#token=abc');

    completarContrasena('corta', 'otra');
    // El envío es asíncrono: se espera a que termine cualquier tarea pendiente antes de afirmar que no ocurrió.
    await new Promise((resolver) => setTimeout(resolver, 50));

    const alerta = screen.getByRole('alert');
    expect(alerta).toHaveTextContent('Debe tener al menos 8 caracteres.');
    expect(alerta).toHaveTextContent('Las contraseñas no coinciden.');
    expect(fetchFalso).not.toHaveBeenCalled();
  });

  it('envía el token del enlace y confirma el cambio', async () => {
    const fetchFalso = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchFalso);
    mostrar('/admin/recuperar/nueva#token=abc');

    completarContrasena('Nueva456#');

    expect(await screen.findByRole('heading', { name: 'Contraseña actualizada' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Ingresar al panel' })).toBeInTheDocument();
    const [ruta, opciones] = fetchFalso.mock.calls[0];
    expect(ruta).toBe('/api/acceso/recuperacion/confirmar');
    expect(JSON.parse(opciones.body)).toEqual({ token: 'abc', nuevaContrasena: 'Nueva456#' });
  });

  it('si el enlace venció o ya se usó, muestra el mensaje del servidor', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(400,
      { detail: 'El enlace no es válido, venció o ya se usó. Pedí uno nuevo.' })));
    mostrar('/admin/recuperar/nueva#token=abc');

    completarContrasena('Nueva456#');

    expect(await screen.findByRole('alert')).toHaveTextContent('El enlace no es válido, venció o ya se usó.');
    expect(screen.getByRole('link', { name: 'Pedir un enlace nuevo' })).toBeInTheDocument();
  });

  it('si el servidor rechaza la contraseña, muestra sus requisitos y permite reintentar', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(422,
      { detail: 'La contraseña no cumple los requisitos.', errores: ['Requisito del servidor.'] })));
    mostrar('/admin/recuperar/nueva#token=abc');

    completarContrasena('Nueva456#');

    expect(await screen.findByRole('alert')).toHaveTextContent('Requisito del servidor.');
    expect(screen.getByRole('button', { name: 'Guardar contraseña' })).toBeEnabled();
  });
});
