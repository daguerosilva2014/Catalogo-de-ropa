package com.catalogoropa.catalogo;

import com.catalogoropa.comun.Telefono;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/** Arma el texto de la consulta que el cliente envía por WhatsApp, con los datos ya verificados. */
final class MensajeConsulta {

    record Linea(String prenda, Talle talle, String color, int cantidad, BigDecimal precio) {

        BigDecimal subtotal() {
            return precio.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    private MensajeConsulta() {
    }

    static String armar(String nombre, Telefono telefono, List<Linea> lineas) {
        StringBuilder mensaje = new StringBuilder()
                .append("Hola, soy ").append(nombre).append(" (").append(telefono.numero()).append(").")
                .append(" Quiero consultar por:\n");
        BigDecimal total = BigDecimal.ZERO;
        for (Linea linea : lineas) {
            mensaje.append("- ").append(linea.prenda())
                    .append(", talle ").append(linea.talle())
                    .append(", color ").append(linea.color())
                    .append(": ").append(linea.cantidad()).append(" × ").append(precio(linea.precio()))
                    .append(" = ").append(precio(linea.subtotal())).append('\n');
            total = total.add(linea.subtotal());
        }
        return mensaje
                .append("Total estimado: ").append(precio(total)).append('\n')
                .append("Entiendo que la disponibilidad se tiene que confirmar.")
                .toString();
    }

    /** 40000 → "$ 40.000,00". Se arma con un patrón fijo para no depender del idioma del servidor. */
    static String precio(BigDecimal valor) {
        // DecimalFormat no es seguro entre hilos: se crea uno por uso.
        DecimalFormat formato = new DecimalFormat("$ #,##0.00", DecimalFormatSymbols.getInstance(Locale.of("es", "AR")));
        return formato.format(valor);
    }
}
