import { fireEvent, render, screen, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Rutas } from '../../app/App.jsx';

function json(status, cuerpo) {
  return new Response(JSON.stringify(cuerpo), { status, headers: { 'Content-Type': 'application/json' } });
}

// Blanco está agotado por completo; en Negro falta el talle L.
const REMERA = {
  id: 10,
  nombre: 'Remera básica',
  descripcion: 'Algodón peinado.',
  categoria: { id: 2, nombre: 'Remeras' },
  precio: 20000,
  sinStock: false,
  variantes: [
    { id: 1, talle: 'M', color: 'Blanco', disponible: false },
    { id: 2, talle: 'S', color: 'Negro', disponible: true },
    { id: 3, talle: 'M', color: 'Negro', disponible: true },
    { id: 4, talle: 'L', color: 'Negro', disponible: false },
  ],
  fotos: [
    { color: 'Blanco', url: '/imagenes/blanco.jpg' },
    { color: 'Negro', url: '/imagenes/negro-1.jpg' },
    { color: 'Negro', url: '/imagenes/negro-2.jpg' },
  ],
};

function mostrar(responder) {
  vi.stubGlobal('fetch', vi.fn(async () => responder()));
  render(
    <MemoryRouter initialEntries={['/productos/10']}>
      <Rutas />
    </MemoryRouter>,
  );
}

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('detalle público de una prenda', () => {
  it('abre en el primer color con stock y muestra sus fotos y talles', async () => {
    mostrar(() => json(200, REMERA));

    expect(await screen.findByRole('heading', { name: 'Remera básica' })).toBeInTheDocument();
    expect(screen.getByText('Algodón peinado.')).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: 'Negro' })).toBeChecked();

    const fotos = within(screen.getByRole('list', { name: 'Fotos en color Negro' })).getAllByRole('img');
    expect(fotos.map((foto) => foto.getAttribute('src'))).toEqual(['/imagenes/negro-1.jpg', '/imagenes/negro-2.jpg']);
    expect(fotos[0]).toHaveAccessibleName('Remera básica, color Negro, foto 1 de 2');

    const talles = within(screen.getByRole('group', { name: 'Talle' }));
    expect(talles.getByRole('radio', { name: 'S' })).toBeEnabled();
    // El talle agotado se anuncia con texto, no solo con un estilo.
    expect(talles.getByRole('radio', { name: 'L (sin stock)' })).toBeDisabled();
  });

  it('al cambiar de color muestra sus fotos y talles y descarta un talle que ya no aplica', async () => {
    mostrar(() => json(200, REMERA));

    fireEvent.click(await screen.findByRole('radio', { name: 'M' }));
    expect(screen.getByRole('radio', { name: 'M' })).toBeChecked();

    fireEvent.click(screen.getByRole('radio', { name: 'Blanco' }));

    const fotos = within(screen.getByRole('list', { name: 'Fotos en color Blanco' })).getAllByRole('img');
    expect(fotos.map((foto) => foto.getAttribute('src'))).toEqual(['/imagenes/blanco.jpg']);
    const talle = within(screen.getByRole('group', { name: 'Talle' })).getByRole('radio', { name: 'M (sin stock)' });
    expect(talle).toBeDisabled();
    expect(talle).not.toBeChecked();
  });

  it('las miniaturas marcan la foto que se está viendo', async () => {
    mostrar(() => json(200, REMERA));

    const segunda = await screen.findByRole('button', { name: 'Ver foto 2 de 2' });
    expect(screen.getByRole('button', { name: 'Ver foto 1 de 2' })).toHaveAttribute('aria-current', 'true');

    fireEvent.click(segunda);
    expect(segunda).toHaveAttribute('aria-current', 'true');

    // Un color con una sola foto no necesita miniaturas.
    fireEvent.click(screen.getByRole('radio', { name: 'Blanco' }));
    expect(screen.queryByRole('button', { name: /Ver foto/ })).not.toBeInTheDocument();
  });

  it('marca la prenda agotada como sin stock', async () => {
    mostrar(() => json(200, {
      ...REMERA,
      sinStock: true,
      variantes: REMERA.variantes.map((v) => ({ ...v, disponible: false })),
    }));

    expect(await screen.findByText('Sin stock')).toBeInTheDocument();
    // Sin colores disponibles, se muestra el primero.
    expect(screen.getByRole('radio', { name: 'Blanco' })).toBeChecked();
  });

  it('informa cuando la prenda no existe o no está publicada', async () => {
    mostrar(() => json(404, { detail: 'No se encontró la prenda.' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Esta prenda no existe o ya no está disponible.');
    expect(screen.getByRole('link', { name: '← Volver al catálogo' })).toHaveAttribute('href', '/');
  });
});
