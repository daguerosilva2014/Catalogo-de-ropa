package com.catalogoropa.catalogo;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Número de WhatsApp de Argentina, normalizado como {@code +549} seguido del código de área y el número
 * (10 dígitos). Se admiten espacios, guiones, paréntesis, el prefijo {@code +54 9} y el {@code 0} inicial.
 *
 * <p>El {@code 15} no se admite: no se puede quitar sin conocer el largo del código de área. Que el formato
 * sea válido no acredita que el número exista ni que sea de quien lo ingresa.
 */
public record Telefono(String numero) {

    public static final String MENSAJE_FORMATO =
            "Ingresá el código de área y el número, sin el 15. Por ejemplo: 11 2345 6789 o 351 234 5678.";

    private static final Pattern SEPARADORES = Pattern.compile("[\\s()\\-]");
    private static final Pattern DIEZ_DIGITOS = Pattern.compile("[1-9]\\d{9}");

    /** El número normalizado, o vacío si el formato no es válido. */
    public static Optional<Telefono> desde(String ingresado) {
        if (ingresado == null) {
            return Optional.empty();
        }
        String digitos = SEPARADORES.matcher(ingresado).replaceAll("");
        if (digitos.startsWith("+549")) {
            digitos = digitos.substring(4);
        } else if (digitos.startsWith("0")) {
            digitos = digitos.substring(1);
        }
        return DIEZ_DIGITOS.matcher(digitos).matches() ? Optional.of(new Telefono("+549" + digitos)) : Optional.empty();
    }
}
