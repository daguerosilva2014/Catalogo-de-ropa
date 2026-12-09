import { afterEach, describe, expect, it, vi } from 'vitest';
import { ErrorApi, post } from './api.js';

function respuestaJson(status, cuerpo, tipo = 'application/json') {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': tipo } });
}

function borrarCookieCsrf() {
  document.cookie = 'XSRF-TOKEN=; max-age=0';
}

afterEach(() => {
  vi.unstubAllGlobals();
  borrarCookieCsrf();
});

describe('api', () => {
  it('envía el cuerpo como JSON y el token CSRF de la cookie en el header', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    const fetchFalso = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchFalso);

    const resultado = await post('/api/acceso/login', { correo: 'a@b.com' });

    expect(resultado).toBeNull();
    expect(fetchFalso).toHaveBeenCalledTimes(1);
    const [ruta, opciones] = fetchFalso.mock.calls[0];
    expect(ruta).toBe('/api/acceso/login');
    expect(opciones.method).toBe('POST');
    expect(opciones.headers['X-XSRF-TOKEN']).toBe('token-123');
    expect(opciones.headers['Content-Type']).toBe('application/json');
    expect(JSON.parse(opciones.body)).toEqual({ correo: 'a@b.com' });
  });

  it('envía un FormData sin convertirlo a JSON ni fijar el Content-Type', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    const fetchFalso = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    vi.stubGlobal('fetch', fetchFalso);
    const datos = new FormData();
    datos.append('color', 'Negro');

    await post('/api/admin/productos/1/fotos', datos);

    const [, opciones] = fetchFalso.mock.calls[0];
    expect(opciones.body).toBe(datos);
    expect(opciones.headers['Content-Type']).toBeUndefined();
    expect(opciones.headers['X-XSRF-TOKEN']).toBe('token-123');
  });

  it('si falta la cookie CSRF, consulta la sesión para obtenerla antes de enviar', async () => {
    const fetchFalso = vi.fn(async (ruta) => {
      if (ruta === '/api/acceso/sesion') {
        // Simula la cookie que deja el backend al consultar la sesión.
        document.cookie = 'XSRF-TOKEN=token-nuevo';
        return new Response(null, { status: 401 });
      }
      return new Response(null, { status: 204 });
    });
    vi.stubGlobal('fetch', fetchFalso);

    await post('/api/acceso/logout');

    expect(fetchFalso.mock.calls.map(([ruta]) => ruta)).toEqual(['/api/acceso/sesion', '/api/acceso/logout']);
    expect(fetchFalso.mock.calls[1][1].headers['X-XSRF-TOKEN']).toBe('token-nuevo');
  });

  it('convierte un ProblemDetail en un ErrorApi con el estado, el detalle y los errores', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuestaJson(422,
      { title: 'Contraseña inválida', detail: 'La contraseña no cumple los requisitos.', errores: ['Debe incluir un número.'] },
      'application/problem+json')));

    const error = await post('/api/acceso/recuperacion/confirmar', {}).catch((e) => e);

    expect(error).toBeInstanceOf(ErrorApi);
    expect(error.status).toBe(422);
    expect(error.message).toBe('La contraseña no cumple los requisitos.');
    expect(error.errores).toEqual(['Debe incluir un número.']);
  });

  it('expone los mensajes por campo de una validación', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(respuestaJson(400,
      { detail: 'Revisá los datos ingresados.', campos: { nombre: 'Completá este dato.' } },
      'application/problem+json')));

    const error = await post('/api/admin/categorias', {}).catch((e) => e);

    expect(error.message).toBe('Revisá los datos ingresados.');
    expect(error.campos).toEqual({ nombre: 'Completá este dato.' });
    expect(error.errores).toEqual([]);
  });

  it('usa un mensaje genérico si el error no trae detalle', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('<html>', { status: 502 })));

    await expect(post('/api/algo')).rejects.toMatchObject({
      status: 502,
      message: 'Ocurrió un error inesperado. Volvé a intentarlo.',
    });
  });

  it('informa cuando no se puede conectar con el servidor', async () => {
    document.cookie = 'XSRF-TOKEN=token-123';
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')));

    await expect(post('/api/acceso/login', {})).rejects.toMatchObject({
      status: 0,
      message: 'No se pudo conectar con el servidor.',
    });
  });
});
