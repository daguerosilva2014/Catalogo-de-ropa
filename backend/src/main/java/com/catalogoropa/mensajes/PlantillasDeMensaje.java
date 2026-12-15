package com.catalogoropa.mensajes;

import com.catalogoropa.mensajes.TipoMensaje.Marcador;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Los textos de los mensajes de WhatsApp: el que eligió el administrador o, si no eligió ninguno, el original. */
@Service
public class PlantillasDeMensaje {

    // Cualquier texto entre llaves, sin espacios: así un marcador mal escrito, como {teléfono} o {Nombre},
    // se rechaza al guardar en lugar de quedar como texto literal en los mensajes.
    private static final Pattern MARCADOR = Pattern.compile("\\{([^{}\\s]+)\\}");

    public record Plantilla(String texto, boolean modificado) {
    }

    private final PlantillaMensajeRepository plantillas;

    public PlantillasDeMensaje(PlantillaMensajeRepository plantillas) {
        this.plantillas = plantillas;
    }

    @Transactional(readOnly = true)
    public Plantilla obtener(TipoMensaje tipo) {
        return plantillas.findById(tipo)
                .map(p -> new Plantilla(p.getTexto(), true))
                .orElseGet(() -> new Plantilla(tipo.textoOriginal(), false));
    }

    /** El texto vigente con los marcadores reemplazados por los valores. */
    @Transactional(readOnly = true)
    public String completar(TipoMensaje tipo, Map<String, String> valores) {
        return reemplazar(obtener(tipo).texto(), valores);
    }

    /** El texto vigente completado con los datos de ejemplo del tipo, para la vista previa del panel. */
    public String ejemplo(String texto, TipoMensaje tipo) {
        return reemplazar(texto, tipo.valoresDeEjemplo());
    }

    @Transactional
    public Plantilla guardar(TipoMensaje tipo, String texto) {
        String limpio = texto.strip();
        validar(tipo, limpio);
        plantillas.findById(tipo).ifPresentOrElse(
                p -> p.cambiarTexto(limpio),
                () -> plantillas.save(new PlantillaMensaje(tipo, limpio)));
        return new Plantilla(limpio, true);
    }

    @Transactional
    public Plantilla restaurar(TipoMensaje tipo) {
        plantillas.deleteById(tipo);
        return new Plantilla(tipo.textoOriginal(), false);
    }

    /**
     * Reemplaza todos los marcadores en una sola pasada. Los valores insertados no se vuelven a revisar: si un
     * cliente se llama "{total}", el mensaje muestra ese texto y no el total. Un marcador sin valor queda igual.
     */
    public static String reemplazar(String texto, Map<String, String> valores) {
        return MARCADOR.matcher(texto).replaceAll(coincidencia -> {
            String valor = valores.getOrDefault(coincidencia.group(1), coincidencia.group());
            // quoteReplacement: sin esto, un "$" en el valor (por ejemplo, en un precio) se tomaría como referencia.
            return Matcher.quoteReplacement(valor);
        });
    }

    private static void validar(TipoMensaje tipo, String texto) {
        Set<String> validos = new LinkedHashSet<>(tipo.marcadores().stream().map(Marcador::nombre).toList());
        Set<String> usados = new LinkedHashSet<>();
        MARCADOR.matcher(texto).results().forEach(r -> usados.add(r.group(1)));

        List<String> desconocidos = usados.stream().filter(m -> !validos.contains(m)).toList();
        if (!desconocidos.isEmpty()) {
            throw new PlantillaInvalidaException(
                    (desconocidos.size() == 1
                            ? enLlaves(desconocidos) + " no es un marcador válido. "
                            : enLlaves(desconocidos) + " no son marcadores válidos. ")
                    + "Podés usar " + enLlaves(List.copyOf(validos)) + ".");
        }
        List<String> faltantes = tipo.marcadores().stream()
                .filter(Marcador::obligatorio).map(Marcador::nombre)
                .filter(m -> !usados.contains(m)).toList();
        if (!faltantes.isEmpty()) {
            throw new PlantillaInvalidaException(faltantes.size() == 1
                    ? "Falta el marcador " + enLlaves(faltantes) + "."
                    : "Faltan los marcadores " + enLlaves(faltantes) + ".");
        }
    }

    /** [a, b, c] → "{a}, {b} y {c}". */
    private static String enLlaves(List<String> nombres) {
        List<String> conLlaves = nombres.stream().map(n -> "{" + n + "}").toList();
        if (conLlaves.size() == 1) {
            return conLlaves.getFirst();
        }
        return String.join(", ", conLlaves.subList(0, conLlaves.size() - 1)) + " y " + conLlaves.getLast();
    }
}
