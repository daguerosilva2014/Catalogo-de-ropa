import { describe, expect, it } from 'vitest';
import { incumplimientosContrasena } from './politicaContrasena.js';

describe('incumplimientosContrasena', () => {
  it('acepta una contraseña que cumple todo', () => {
    expect(incumplimientosContrasena('Clave123!')).toEqual([]);
  });

  it('informa cada requisito que falta', () => {
    expect(incumplimientosContrasena('abc')).toEqual([
      'Debe tener al menos 8 caracteres.',
      'Debe incluir una letra mayúscula.',
      'Debe incluir un número.',
      'Debe incluir un carácter especial (por ejemplo ! @ # -).',
    ]);
  });

  it('el espacio se permite pero no cuenta como carácter especial', () => {
    expect(incumplimientosContrasena('Clave 123')).toEqual([
      'Debe incluir un carácter especial (por ejemplo ! @ # -).',
    ]);
    expect(incumplimientosContrasena('Clave 123!')).toEqual([]);
  });

  it('las letras con acento y la ñ cuentan como mayúsculas o minúsculas', () => {
    expect(incumplimientosContrasena('ÑANDÚ123!')).toEqual(['Debe incluir una letra minúscula.']);
    expect(incumplimientosContrasena('ñandú123!')).toEqual(['Debe incluir una letra mayúscula.']);
  });

  it('cuenta caracteres reales y no unidades de JavaScript: 64 emojis están dentro del límite de caracteres', () => {
    const emojis = '😀'.repeat(60) + 'Aa1';
    // 63 caracteres, pero 60 × 4 + 3 = 243 bytes: lo rechaza el límite de BCrypt, no el de 64 caracteres.
    expect(incumplimientosContrasena(emojis)).toEqual(['Es demasiado larga: usá menos acentos, símbolos o emojis.']);
  });

  it('respeta los límites de 8 y 64 caracteres', () => {
    expect(incumplimientosContrasena('Aa1!' + 'x'.repeat(4))).toEqual([]);
    expect(incumplimientosContrasena('Aa1!' + 'x'.repeat(60))).toEqual([]);
    expect(incumplimientosContrasena('Aa1!' + 'x'.repeat(61))).toEqual(['Debe tener como máximo 64 caracteres.']);
  });
});
