import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: { proxy: { '/api': 'http://localhost:8080', '/imagenes': 'http://localhost:8080' } },
  // Vitest: simula un navegador con jsdom.
  test: {
    environment: 'jsdom',
    setupFiles: './src/pruebas/configuracion.js',
  },
});
