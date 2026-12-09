package com.catalogoropa.seguridad;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reglas que debe cumplir una contraseña nueva, tanto al crear la cuenta inicial como al recuperarla.
 */
public final class PoliticaContrasena {

    static final int MINIMO_CARACTERES = 8;
    static final int MAXIMO_CARACTERES = 64;
    // BCrypt solo usa los primeros 72 bytes: más allá, dos contraseñas distintas darían el mismo hash.
    static final int MAXIMO_BYTES = 72;

    private PoliticaContrasena() {
    }

    /**
     * Devuelve los requisitos que la contraseña no cumple; una lista vacía significa que es válida.
     */
    public static List<String> incumplimientos(String contrasena) {
        String valor = contrasena == null ? "" : contrasena;
        List<String> errores = new ArrayList<>();

        int caracteres = valor.codePointCount(0, valor.length());
        if (caracteres < MINIMO_CARACTERES) {
            errores.add("Debe tener al menos " + MINIMO_CARACTERES + " caracteres.");
        } else if (caracteres > MAXIMO_CARACTERES) {
            errores.add("Debe tener como máximo " + MAXIMO_CARACTERES + " caracteres.");
        } else if (valor.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            errores.add("Es demasiado larga: usá menos acentos, símbolos o emojis.");
        }

        if (valor.codePoints().noneMatch(Character::isUpperCase)) {
            errores.add("Debe incluir una letra mayúscula.");
        }
        if (valor.codePoints().noneMatch(Character::isLowerCase)) {
            errores.add("Debe incluir una letra minúscula.");
        }
        if (valor.codePoints().noneMatch(Character::isDigit)) {
            errores.add("Debe incluir un número.");
        }
        if (valor.codePoints().noneMatch(PoliticaContrasena::esCaracterEspecial)) {
            errores.add("Debe incluir un carácter especial (por ejemplo ! @ # -).");
        }
        return errores;
    }

    // Los espacios se permiten, pero no cuentan como carácter especial.
    private static boolean esCaracterEspecial(int codePoint) {
        return !Character.isLetterOrDigit(codePoint) && !Character.isWhitespace(codePoint);
    }
}
