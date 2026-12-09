package com.catalogoropa.seguridad;

import java.util.regex.Pattern;

/**
 * Prepara datos ingresados por usuarios para escribirlos en los logs sin exponerlos ni permitir
 * que alteren el formato del registro.
 */
public final class DatosDeRegistro {

    // Caracteres de control y separadores de línea Unicode: con ellos se podrían inventar líneas falsas en el log.
    private static final Pattern CARACTERES_DE_CONTROL = Pattern.compile("[\\p{Cc}\\p{Zl}\\p{Zp}]");
    private static final String OCULTO = "***";

    private DatosDeRegistro() {
    }

    /** "admin@ejemplo.com" → "a***@ejemplo.com". Si no parece un correo, se oculta por completo. */
    public static String correoEnmascarado(String correo) {
        if (correo == null) {
            return OCULTO;
        }
        String limpio = sinCaracteresDeControl(correo.trim());
        int arroba = limpio.lastIndexOf('@');
        if (arroba <= 0) {
            return OCULTO;
        }
        return limpio.charAt(0) + OCULTO + limpio.substring(arroba);
    }

    public static String sinCaracteresDeControl(String texto) {
        return texto == null ? "" : CARACTERES_DE_CONTROL.matcher(texto).replaceAll("");
    }
}
