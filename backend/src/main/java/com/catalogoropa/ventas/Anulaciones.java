package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import com.catalogoropa.inventario.OperacionesDeStock;
import com.catalogoropa.inventario.TipoMovimiento;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Anulación de ventas cargadas por error. El administrador elige cuántas unidades de cada prenda vuelven al stock
 * (por ejemplo, ninguna si la prenda no volvió). La anulación y la reposición se confirman juntas.
 */
@Service
public class Anulaciones {

    /** Unidades de un ítem que vuelven al stock. Quien llama garantiza que no hay ítems repetidos. */
    public record Reposicion(Long itemVentaId, int cantidad) {
    }

    private final Ventas ventas;
    private final OperacionesDeStock operacionesDeStock;

    public Anulaciones(Ventas ventas, OperacionesDeStock operacionesDeStock) {
        this.ventas = ventas;
        this.operacionesDeStock = operacionesDeStock;
    }

    /** Los ítems que no se indican no reponen unidades. Bloquea la venta igual que una devolución. */
    @Transactional
    public DetalleVenta anular(Long ventaId, List<Reposicion> reposiciones) {
        DetalleVenta detalle = ventas.bloquearConDevoluciones(ventaId);
        Venta venta = detalle.venta();
        if (venta.estaAnulada()) {
            throw new ConflictoException("La venta ya está anulada.");
        }
        Map<Long, ItemVenta> itemsDeLaVenta = venta.getItems().stream()
                .collect(Collectors.toMap(ItemVenta::getId, Function.identity()));

        List<String> problemas = new ArrayList<>();
        for (Reposicion reposicion : reposiciones) {
            ItemVenta item = itemsDeLaVenta.get(reposicion.itemVentaId());
            if (item == null) {
                throw new RecursoNoEncontradoException("Una de las prendas no pertenece a esta venta.");
            }
            int sinDevolver = detalle.sinDevolver(item);
            if (reposicion.cantidad() > sinDevolver) {
                problemas.add(item.getNombrePrenda() + " " + item.getColor() + " talle " + item.getTalle()
                        + ": se pueden reponer " + sinDevolver + (sinDevolver == 1 ? " unidad" : " unidades")
                        + " y se indicaron " + reposicion.cantidad() + ".");
            }
        }
        if (!problemas.isEmpty()) {
            throw new OperacionRechazadaException("No se anuló la venta: revisá las cantidades.", problemas);
        }

        venta.anular();

        List<Reposicion> conUnidades = reposiciones.stream().filter(r -> r.cantidad() > 0).toList();
        Map<Long, Variante> variantes = operacionesDeStock
                .bloquearEnOrden(conUnidades.stream()
                        .map(r -> itemsDeLaVenta.get(r.itemVentaId()).getVariante().getId())
                        .toList())
                .stream()
                .collect(Collectors.toMap(Variante::getId, Function.identity()));
        String motivo = "Anulación de la venta n.º " + venta.getId();
        for (Reposicion reposicion : conUnidades) {
            Variante variante = variantes.get(itemsDeLaVenta.get(reposicion.itemVentaId()).getVariante().getId());
            operacionesDeStock.reponer(variante, reposicion.cantidad(), TipoMovimiento.ANULACION, motivo);
        }
        return detalle;
    }
}
