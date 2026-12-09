// Agrega comprobaciones como toBeInTheDocument() y desmonta lo renderizado después de cada prueba.
import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';

afterEach(cleanup);
