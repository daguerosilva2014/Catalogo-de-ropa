package com.catalogoropa.inventario;

import com.catalogoropa.catalogo.Talle;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Ingresos, ajustes e historial de stock. Requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin")
public class InventarioController {

    private final OperacionesDeStock operaciones;

    public InventarioController(OperacionesDeStock operaciones) {
        this.operaciones = operaciones;
    }

    public record SolicitudIngreso(@NotNull @Min(1) @Max(100_000) Integer cantidad) {
    }

    public record SolicitudAjuste(@NotNull @PositiveOrZero @Max(100_000) Integer cantidadFinal,
            @NotBlank @Size(max = 200) String motivo) {
    }

    public record MovimientoRespuesta(Long id, Long varianteId, Talle talle, String color, TipoMovimiento tipo,
            int cambio, int stockResultante, String motivo, Instant fecha) {
        static MovimientoRespuesta de(MovimientoStock m) {
            return new MovimientoRespuesta(m.getId(), m.getVariante().getId(), m.getVariante().getTalle(),
                    m.getVariante().getColor(), m.getTipo(), m.getCambio(), m.getStockResultante(), m.getMotivo(),
                    m.getCreadoEn());
        }
    }

    public record PaginaMovimientos(List<MovimientoRespuesta> movimientos, int pagina, int totalPaginas) {
    }

    @PostMapping("/variantes/{id}/ingresos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoRespuesta registrarIngreso(@PathVariable Long id, @Valid @RequestBody SolicitudIngreso solicitud) {
        return MovimientoRespuesta.de(operaciones.registrarIngreso(id, solicitud.cantidad()));
    }

    @PostMapping("/variantes/{id}/ajustes")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoRespuesta registrarAjuste(@PathVariable Long id, @Valid @RequestBody SolicitudAjuste solicitud) {
        return MovimientoRespuesta.de(operaciones.registrarAjuste(id, solicitud.cantidadFinal(), solicitud.motivo()));
    }

    @GetMapping("/productos/{productoId}/movimientos")
    public PaginaMovimientos historial(@PathVariable Long productoId,
            @RequestParam(defaultValue = "0") int pagina) {
        // Una página negativa se trata como la primera.
        Page<MovimientoStock> resultado = operaciones.historialDeProducto(productoId, Math.max(pagina, 0));
        return new PaginaMovimientos(resultado.getContent().stream().map(MovimientoRespuesta::de).toList(),
                resultado.getNumber(), resultado.getTotalPages());
    }
}
