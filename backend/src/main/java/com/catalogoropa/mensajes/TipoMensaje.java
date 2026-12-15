package com.catalogoropa.mensajes;

import java.util.List;
import java.util.Map;

/** Los mensajes de WhatsApp que el administrador puede editar, con su texto original y sus marcadores. */
public enum TipoMensaje {

    CONSULTA_COMPRA(
            """
            Hola, soy {nombre} ({telefono}). Quiero consultar por:
            {productos}
            Total estimado: {total}
            Entiendo que la disponibilidad se tiene que confirmar.""",
            List.of(
                    new Marcador("nombre", "Nombre del cliente", false),
                    new Marcador("telefono", "WhatsApp del cliente", false),
                    new Marcador("productos", "Las prendas del carrito, una por línea", true),
                    new Marcador("total", "Total estimado", true)),
            // El formato de las líneas imita al de MensajeConsulta (catálogo). Se escribe acá para que este
            // módulo no dependa del catálogo; MensajeConsultaTest avisa si los dos formatos dejan de coincidir.
            Map.of(
                    "nombre", "Ana Pérez",
                    "telefono", "+5491123456789",
                    "productos", """
                            - Remera básica, talle M, color Negro: 2 × $ 20.000,00 = $ 40.000,00
                            - Buzo, talle XL, color Gris: 1 × $ 35.999,90 = $ 35.999,90""",
                    "total", "$ 75.999,90"));

    /** Un dato que el sistema reemplaza en el texto, escrito como {nombre}. */
    public record Marcador(String nombre, String descripcion, boolean obligatorio) {
    }

    private final String textoOriginal;
    private final List<Marcador> marcadores;
    private final Map<String, String> valoresDeEjemplo;

    TipoMensaje(String textoOriginal, List<Marcador> marcadores, Map<String, String> valoresDeEjemplo) {
        this.textoOriginal = textoOriginal;
        this.marcadores = marcadores;
        this.valoresDeEjemplo = valoresDeEjemplo;
    }

    public String textoOriginal() {
        return textoOriginal;
    }

    public List<Marcador> marcadores() {
        return marcadores;
    }

    public Map<String, String> valoresDeEjemplo() {
        return valoresDeEjemplo;
    }
}
