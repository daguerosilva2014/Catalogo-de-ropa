package com.catalogoropa.catalogo;

import com.catalogoropa.catalogo.ConsultasWhatsapp.Item;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.comun.TelefonoArgentino;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Consulta por WhatsApp desde el carrito: pública, sin sesión, pero con token CSRF y límite de intentos. */
@RestController
@RequestMapping("/api/catalogo/consultas")
public class ConsultaController {

    private final ConsultasWhatsapp consultas;

    public ConsultaController(ConsultasWhatsapp consultas) {
        this.consultas = consultas;
    }

    public record SolicitudConsulta(
            @NotBlank @Size(max = 60) String nombre,
            @NotBlank @Size(max = 30) @TelefonoArgentino String telefono,
            @NotNull @Size(min = 1, max = 30, message = "El carrito debe tener entre 1 y 30 prendas.")
            List<@NotNull @Valid ItemSolicitud> items) {

        // El carrito ya agrupa las unidades de una misma variante: una repetida indica una solicitud armada a mano.
        @AssertTrue(message = "Hay prendas repetidas en el carrito.")
        public boolean isSinVariantesRepetidas() {
            if (items == null) {
                return true;
            }
            List<Long> ids = items.stream().filter(Objects::nonNull).map(ItemSolicitud::varianteId).toList();
            return ids.stream().distinct().count() == ids.size();
        }
    }

    public record ItemSolicitud(
            @NotNull Long varianteId,
            @NotNull @Min(1) @Max(10) Integer cantidad,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal precioMostrado) {
    }

    public record RespuestaConsulta(String urlWhatsapp) {
    }

    @PostMapping
    public RespuestaConsulta consultar(@Valid @RequestBody SolicitudConsulta solicitud, HttpServletRequest request) {
        // Los espacios de más y los saltos de línea del nombre se unifican para no desarmar el mensaje.
        String nombre = solicitud.nombre().strip().replaceAll("\\s+", " ");
        // El formato ya se validó con @TelefonoArgentino.
        Telefono telefono = Telefono.desde(solicitud.telefono()).orElseThrow();
        List<Item> items = solicitud.items().stream()
                .map(i -> new Item(i.varianteId(), i.cantidad(), i.precioMostrado()))
                .toList();
        return new RespuestaConsulta(consultas.generarEnlace(nombre, telefono, items, request.getRemoteAddr()));
    }

    @ExceptionHandler(ConsultaConProblemasException.class)
    ProblemDetail conProblemas(ConsultaConProblemasException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Revisá el carrito: algunas prendas cambiaron.");
        problema.setTitle("El carrito tiene cambios");
        problema.setProperty("problemas", e.getProblemas());
        return problema;
    }

    @ExceptionHandler(WhatsappNoConfiguradoException.class)
    ProblemDetail noConfigurado() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Las consultas por WhatsApp no están disponibles en este momento. Probá más tarde.");
        problema.setTitle("Consultas no disponibles");
        return problema;
    }
}
