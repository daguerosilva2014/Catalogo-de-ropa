package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Talle;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.comun.TelefonoArgentino;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registro y consulta de ventas. Al estar bajo /api/admin, requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin/ventas")
public class VentaController {

    private final Ventas ventas;

    public VentaController(Ventas ventas) {
        this.ventas = ventas;
    }

    public record SolicitudVenta(
            @NotBlank @Size(max = 120) String compradorNombre,
            @NotBlank @Size(max = 30) @TelefonoArgentino String compradorTelefono,
            @NotNull CanalVenta canal,
            @NotNull @Size(min = 1, max = 50, message = "La venta debe tener entre 1 y 50 prendas.")
            List<@NotNull @Valid ItemSolicitud> items) {

        // Cada variante va una sola vez, con su cantidad total: así cada ítem se puede devolver sin ambigüedad.
        @AssertTrue(message = "Cada prenda, talle y color puede aparecer una sola vez en la venta.")
        public boolean isSinVariantesRepetidas() {
            if (items == null) {
                return true;
            }
            List<Long> ids = items.stream().filter(Objects::nonNull).map(ItemSolicitud::varianteId).toList();
            return ids.stream().distinct().count() == ids.size();
        }
    }

    public record ItemSolicitud(@NotNull Long varianteId, @NotNull @Min(1) @Max(100_000) Integer cantidad) {
    }

    public record ItemRespuesta(Long id, Long varianteId, String prenda, Talle talle, String color, int cantidad,
            BigDecimal precioUnitario, BigDecimal subtotal) {
        static ItemRespuesta de(ItemVenta item) {
            return new ItemRespuesta(item.getId(), item.getVariante().getId(), item.getNombrePrenda(),
                    item.getTalle(), item.getColor(), item.getCantidad(), item.getPrecioUnitario(),
                    item.getSubtotal());
        }
    }

    public record VentaRespuesta(Long id, String compradorNombre, String compradorTelefono, CanalVenta canal,
            EstadoVenta estado, Instant fecha, BigDecimal total, List<ItemRespuesta> items) {
        static VentaRespuesta de(Venta venta) {
            return new VentaRespuesta(venta.getId(), venta.getCompradorNombre(), venta.getCompradorTelefono(),
                    venta.getCanal(), venta.getEstado(), venta.getCreadaEn(), venta.getTotal(),
                    venta.getItems().stream().map(ItemRespuesta::de).toList());
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VentaRespuesta confirmar(@Valid @RequestBody SolicitudVenta solicitud) {
        // El formato ya se validó con @TelefonoArgentino.
        Telefono telefono = Telefono.desde(solicitud.compradorTelefono()).orElseThrow();
        List<Ventas.ItemSolicitado> items = solicitud.items().stream()
                .map(i -> new Ventas.ItemSolicitado(i.varianteId(), i.cantidad()))
                .toList();
        return VentaRespuesta.de(ventas.confirmar(solicitud.compradorNombre().strip(), telefono,
                solicitud.canal(), items));
    }

    @GetMapping("/{id}")
    public VentaRespuesta detalle(@PathVariable Long id) {
        return VentaRespuesta.de(ventas.buscar(id));
    }

    @ExceptionHandler(VentaRechazadaException.class)
    ProblemDetail ventaRechazada(VentaRechazadaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problema.setTitle("No se pudo registrar la venta");
        problema.setProperty("errores", e.getProblemas());
        return problema;
    }
}
