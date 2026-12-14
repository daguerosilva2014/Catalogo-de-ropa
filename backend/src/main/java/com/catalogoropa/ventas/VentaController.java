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
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Registro y consulta de ventas. Al estar bajo /api/admin, requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin/ventas")
public class VentaController {

    private final Ventas ventas;
    private final Devoluciones devoluciones;
    private final Anulaciones anulaciones;

    public VentaController(Ventas ventas, Devoluciones devoluciones, Anulaciones anulaciones) {
        this.ventas = ventas;
        this.devoluciones = devoluciones;
        this.anulaciones = anulaciones;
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

    public record SolicitudDevolucion(
            @Size(max = 150) String motivo,
            @NotNull @Size(min = 1, max = 50, message = "Indicá al menos una prenda para devolver.")
            List<@NotNull @Valid ItemDevolucionSolicitud> items) {

        @AssertTrue(message = "Cada prenda puede aparecer una sola vez en la devolución.")
        public boolean isSinItemsRepetidos() {
            if (items == null) {
                return true;
            }
            List<Long> ids = items.stream().filter(Objects::nonNull).map(ItemDevolucionSolicitud::itemVentaId)
                    .toList();
            return ids.stream().distinct().count() == ids.size();
        }
    }

    public record ItemDevolucionSolicitud(@NotNull Long itemVentaId,
            @NotNull @Min(1) @Max(100_000) Integer cantidad) {
    }

    /** Los ítems que no se indican no reponen unidades; una lista vacía anula sin reponer nada. */
    public record SolicitudAnulacion(
            @NotNull @Size(max = 50) List<@NotNull @Valid ReposicionSolicitud> items) {

        @AssertTrue(message = "Cada prenda puede aparecer una sola vez en la anulación.")
        public boolean isSinItemsRepetidos() {
            if (items == null) {
                return true;
            }
            List<Long> ids = items.stream().filter(Objects::nonNull).map(ReposicionSolicitud::itemVentaId).toList();
            return ids.stream().distinct().count() == ids.size();
        }
    }

    public record ReposicionSolicitud(@NotNull Long itemVentaId,
            @NotNull @PositiveOrZero @Max(100_000) Integer cantidadAReponer) {
    }

    public record ItemRespuesta(Long id, Long varianteId, String prenda, Talle talle, String color, int cantidad,
            BigDecimal precioUnitario, BigDecimal subtotal, int devueltas, int disponiblesParaDevolver) {
        static ItemRespuesta de(ItemVenta item, DetalleVenta detalle) {
            return new ItemRespuesta(item.getId(), item.getVariante().getId(), item.getNombrePrenda(),
                    item.getTalle(), item.getColor(), item.getCantidad(), item.getPrecioUnitario(),
                    item.getSubtotal(), detalle.devueltas(item), detalle.disponiblesParaDevolver(item));
        }
    }

    public record ItemDevueltoRespuesta(Long itemVentaId, int cantidad) {
    }

    public record DevolucionRespuesta(Long id, Instant fecha, String motivo, List<ItemDevueltoRespuesta> items) {
        static DevolucionRespuesta de(Devolucion devolucion) {
            return new DevolucionRespuesta(devolucion.getId(), devolucion.getCreadaEn(), devolucion.getMotivo(),
                    devolucion.getItems().stream()
                            .map(i -> new ItemDevueltoRespuesta(i.getItemVenta().getId(), i.getCantidad()))
                            .toList());
        }
    }

    public record VentaRespuesta(Long id, String compradorNombre, String compradorTelefono, CanalVenta canal,
            EstadoVenta estado, Instant fecha, Instant fechaAnulacion, BigDecimal total, List<ItemRespuesta> items,
            List<DevolucionRespuesta> devoluciones) {
        static VentaRespuesta de(DetalleVenta detalle) {
            Venta venta = detalle.venta();
            return new VentaRespuesta(venta.getId(), venta.getCompradorNombre(), venta.getCompradorTelefono(),
                    venta.getCanal(), venta.getEstado(), venta.getCreadaEn(), venta.getAnuladaEn(), venta.getTotal(),
                    venta.getItems().stream().map(item -> ItemRespuesta.de(item, detalle)).toList(),
                    detalle.devoluciones().stream().map(DevolucionRespuesta::de).toList());
        }
    }

    public record PaginaVentas(List<VentaResumen> ventas, int pagina, int totalPaginas) {
    }

    @GetMapping
    public PaginaVentas listar(@RequestParam(required = false) String buscar,
            @RequestParam(defaultValue = "0") int pagina) {
        // Una página negativa se trata como la primera.
        Page<VentaResumen> resultado = ventas.listar(buscar, Math.max(pagina, 0));
        return new PaginaVentas(resultado.getContent(), resultado.getNumber(), resultado.getTotalPages());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VentaRespuesta confirmar(@Valid @RequestBody SolicitudVenta solicitud) {
        // El formato ya se validó con @TelefonoArgentino.
        Telefono telefono = Telefono.desde(solicitud.compradorTelefono()).orElseThrow();
        List<Ventas.ItemSolicitado> items = solicitud.items().stream()
                .map(i -> new Ventas.ItemSolicitado(i.varianteId(), i.cantidad()))
                .toList();
        Venta venta = ventas.confirmar(solicitud.compradorNombre().strip(), telefono, solicitud.canal(), items);
        return VentaRespuesta.de(new DetalleVenta(venta, List.of()));
    }

    @GetMapping("/{id}")
    public VentaRespuesta detalle(@PathVariable Long id) {
        return VentaRespuesta.de(ventas.buscar(id));
    }

    @PostMapping("/{id}/devoluciones")
    @ResponseStatus(HttpStatus.CREATED)
    public VentaRespuesta registrarDevolucion(@PathVariable Long id,
            @Valid @RequestBody SolicitudDevolucion solicitud) {
        // Un motivo vacío o con solo espacios se guarda como "sin motivo".
        String motivo = solicitud.motivo() == null || solicitud.motivo().isBlank() ? null : solicitud.motivo().strip();
        List<Devoluciones.ItemDevuelto> items = solicitud.items().stream()
                .map(i -> new Devoluciones.ItemDevuelto(i.itemVentaId(), i.cantidad()))
                .toList();
        return VentaRespuesta.de(devoluciones.registrar(id, motivo, items));
    }

    @PostMapping("/{id}/anulacion")
    public VentaRespuesta anular(@PathVariable Long id, @Valid @RequestBody SolicitudAnulacion solicitud) {
        List<Anulaciones.Reposicion> reposiciones = solicitud.items().stream()
                .map(i -> new Anulaciones.Reposicion(i.itemVentaId(), i.cantidadAReponer()))
                .toList();
        return VentaRespuesta.de(anulaciones.anular(id, reposiciones));
    }

    @ExceptionHandler(OperacionRechazadaException.class)
    ProblemDetail operacionRechazada(OperacionRechazadaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problema.setTitle("No se pudo completar la operación");
        problema.setProperty("errores", e.getProblemas());
        return problema;
    }
}
