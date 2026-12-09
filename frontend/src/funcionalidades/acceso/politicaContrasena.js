// Copia de cortesía de PoliticaContrasena del backend: avisa antes de enviar, pero quien decide es el servidor.
// Si cambia la regla, hay que cambiarla en los dos lados.

const MINIMO_CARACTERES = 8;
const MAXIMO_CARACTERES = 64;
// BCrypt solo usa los primeros 72 bytes de la contraseña.
const MAXIMO_BYTES = 72;

export function incumplimientosContrasena(contrasena) {
  const valor = contrasena ?? '';
  const errores = [];

  // [...valor] separa por caracteres reales: un emoji cuenta como uno, igual que en el backend.
  const caracteres = [...valor].length;
  if (caracteres < MINIMO_CARACTERES) {
    errores.push(`Debe tener al menos ${MINIMO_CARACTERES} caracteres.`);
  } else if (caracteres > MAXIMO_CARACTERES) {
    errores.push(`Debe tener como máximo ${MAXIMO_CARACTERES} caracteres.`);
  } else if (new TextEncoder().encode(valor).length > MAXIMO_BYTES) {
    errores.push('Es demasiado larga: usá menos acentos, símbolos o emojis.');
  }

  if (!/\p{Lu}/u.test(valor)) {
    errores.push('Debe incluir una letra mayúscula.');
  }
  if (!/\p{Ll}/u.test(valor)) {
    errores.push('Debe incluir una letra minúscula.');
  }
  if (!/\p{Nd}/u.test(valor)) {
    errores.push('Debe incluir un número.');
  }
  // Especial: cualquier cosa que no sea letra, número ni espacio.
  if (!/[^\p{L}\p{Nd}\s]/u.test(valor)) {
    errores.push('Debe incluir un carácter especial (por ejemplo ! @ # -).');
  }
  return errores;
}
