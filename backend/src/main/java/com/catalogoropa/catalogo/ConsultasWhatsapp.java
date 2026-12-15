package com.catalogoropa.catalogo;

import com.catalogoropa.comun.DemasiadosIntentosException;
import com.catalogoropa.comun.LimitadorDeIntentos;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.mensajes.PlantillasDeMensaje;
import com.catalogoropa.mensajes.TipoMensaje;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verifica el carrito de un cliente (disponibilidad, stock y precios) y devuelve el enlace de WhatsApp con la
 * consulta armada. No guarda datos ni reserva stock: el stock puede cambiar después de abrir WhatsApp.
 */
@Service
public class ConsultasWhatsapp {

    static final int MAXIMO_POR_IP = 10;
    static final Duration VENTANA = Duration.ofMinutes(15);

    public record Item(Long varianteId, int cantidad, BigDecimal precioMostrado) {
    }

    public enum TipoProblema { NO_DISPONIBLE, SIN_STOCK, PRECIO_CAMBIADO }

    /** {@code precioActual} solo se informa cuando el precio cambió. */
    public record Problema(Long varianteId, TipoProblema tipo, String mensaje, BigDecimal precioActual) {
    }

    private final VarianteRepository variantes;
    private final PlantillasDeMensaje plantillas;
    // Solo dígitos con el código de país, por ejemplo 5491123456789. Vacío: la consulta no está disponible.
    private final String numeroNegocio;
    // Cuenta cada intento, también los rechazados por stock o precio: limita cuántas consultas se generan.
    private final LimitadorDeIntentos intentosPorIp;

    public ConsultasWhatsapp(VarianteRepository variantes, PlantillasDeMensaje plantillas,
            @Value("${app.whatsapp.numero:}") String numeroNegocio) {
        if (!numeroNegocio.isBlank() && !numeroNegocio.matches("\\d{8,15}")) {
            // Mejor que el backend no arranque a que genere enlaces que no funcionan.
            throw new IllegalStateException("app.whatsapp.numero debe tener solo dígitos, con el código de país.");
        }
        this.variantes = variantes;
        this.plantillas = plantillas;
        this.numeroNegocio = numeroNegocio;
        this.intentosPorIp = new LimitadorDeIntentos(MAXIMO_POR_IP, VENTANA, Clock.systemUTC());
    }

    /**
     * Devuelve el enlace de WhatsApp. Si algún ítem tiene problemas, los informa todos juntos con
     * {@link ConsultaConProblemasException}.
     */
    @Transactional(readOnly = true)
    public String generarEnlace(String nombre, Telefono telefono, List<Item> items, String ip) {
        if (numeroNegocio.isBlank()) {
            throw new WhatsappNoConfiguradoException();
        }
        Duration espera = intentosPorIp.tiempoDeEspera(ip);
        if (!espera.isZero()) {
            throw new DemasiadosIntentosException(espera);
        }
        intentosPorIp.registrarFallo(ip);

        Map<Long, Variante> encontradas = variantes.findAllById(items.stream().map(Item::varianteId).toList())
                .stream().collect(Collectors.toMap(Variante::getId, Function.identity()));
        List<Problema> problemas = new ArrayList<>();
        List<MensajeConsulta.Linea> lineas = new ArrayList<>();
        for (Item item : items) {
            Variante variante = encontradas.get(item.varianteId());
            if (variante == null || !variante.getProducto().estaPublicado()) {
                problemas.add(new Problema(item.varianteId(), TipoProblema.NO_DISPONIBLE,
                        "Ya no está disponible.", null));
                continue;
            }
            Producto producto = variante.getProducto();
            if (variante.getStock() < item.cantidad()) {
                // No se informa cuántas unidades hay: el stock no es público.
                problemas.add(new Problema(item.varianteId(), TipoProblema.SIN_STOCK,
                        "No hay unidades suficientes. Quitala o probá con menos unidades.", null));
            }
            if (producto.getPrecio().compareTo(item.precioMostrado()) != 0) {
                problemas.add(new Problema(item.varianteId(), TipoProblema.PRECIO_CAMBIADO,
                        "El precio cambió a " + MensajeConsulta.precio(producto.getPrecio()) + ".",
                        producto.getPrecio()));
            }
            lineas.add(new MensajeConsulta.Linea(producto.getNombre(), variante.getTalle(), variante.getColor(),
                    item.cantidad(), producto.getPrecio()));
        }
        if (!problemas.isEmpty()) {
            throw new ConsultaConProblemasException(problemas);
        }

        String mensaje = plantillas.completar(TipoMensaje.CONSULTA_COMPRA,
                MensajeConsulta.valores(nombre, telefono, lineas));
        // URLEncoder codifica los espacios como "+"; en el enlace se usan %20, que WhatsApp interpreta siempre.
        return "https://wa.me/" + numeroNegocio + "?text="
                + URLEncoder.encode(mensaje, StandardCharsets.UTF_8).replace("+", "%20");
    }

    void reiniciarLimite() {
        intentosPorIp.vaciar();
    }
}
