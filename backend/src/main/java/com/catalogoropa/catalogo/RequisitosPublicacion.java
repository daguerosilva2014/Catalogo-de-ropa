package com.catalogoropa.catalogo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Qué le falta a una prenda para poder publicarse. Es la única definición de la regla: se usa al publicar,
 * para mostrar lo que falta en el panel y para impedir que una prenda publicada quede incompleta.
 */
final class RequisitosPublicacion {

    private RequisitosPublicacion() {
    }

    /** Lista vacía si la prenda se puede publicar. El nombre no se controla porque siempre es obligatorio. */
    static List<String> faltantes(Producto producto, List<Variante> variantes, List<Foto> fotos) {
        List<String> faltantes = new ArrayList<>();
        if (producto.getDescripcion() == null) {
            faltantes.add("Falta la descripción.");
        }
        if (producto.getCategoria() == null) {
            faltantes.add("Falta la categoría.");
        }
        if (producto.getPrecio() == null) {
            faltantes.add("Falta el precio.");
        }
        if (variantes.isEmpty()) {
            faltantes.add("Falta al menos una variante.");
        }
        for (String color : coloresSinFotos(variantes, fotos)) {
            faltantes.add("Falta una foto del color " + color + ".");
        }
        return faltantes;
    }

    // Colores de las variantes que no tienen ninguna foto, sin repetir y en orden alfabético.
    private static List<String> coloresSinFotos(List<Variante> variantes, List<Foto> fotos) {
        Map<String, String> colores = new LinkedHashMap<>();
        variantes.stream()
                .map(Variante::getColor)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(color -> colores.putIfAbsent(color.toLowerCase(Locale.ROOT), color));
        fotos.forEach(foto -> colores.remove(foto.getColor().toLowerCase(Locale.ROOT)));
        return List.copyOf(colores.values());
    }
}
