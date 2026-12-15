package com.catalogoropa.catalogo;

import com.catalogoropa.comun.Telefono;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Prepara los datos de la consulta que el cliente envía por WhatsApp. El texto lo define la plantilla que
 * edita el administrador (módulo de mensajes).
 */
final class MensajeConsulta {

    record Linea(String prenda, Talle talle, String color, int cantidad, BigDecimal precio) {

        BigDecimal subtotal() {
            return precio.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    private MensajeConsulta() {
    }

    /** Los valores de los marcadores de la plantilla {@code CONSULTA_COMPRA}, con los datos ya verificados. */
    static Map<String, String> valores(String nombre, Telefono telefono, List<Linea> lineas) {
        List<String> productos = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Linea linea : lineas) {
            productos.add("- " + linea.prenda() + ", talle " + linea.talle() + ", color " + linea.color() + ": "
                    + linea.cantidad() + " × " + precio(linea.precio()) + " = " + precio(linea.subtotal()));
            total = total.add(linea.subtotal());
        }
        return Map.of(
                "nombre", nombre,
                "telefono", telefono.numero(),
                "productos", String.join("\n", productos),
                "total", precio(total));
    }

    /** 40000 → "$ 40.000,00". Se arma con un patrón fijo para no depender del idioma del servidor. */
    static String precio(BigDecimal valor) {
        // DecimalFormat no es seguro entre hilos: se crea uno por uso.
        DecimalFormat formato = new DecimalFormat("$ #,##0.00", DecimalFormatSymbols.getInstance(Locale.of("es", "AR")));
        return formato.format(valor);
    }
}
