package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Variante;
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

/** Registro de devoluciones. La devolución y la reposición de su stock se confirman juntas o no se confirman. */
@Service
public class Devoluciones {

    /** Un ítem de la venta y las unidades que se devuelven. Quien llama garantiza que no hay ítems repetidos. */
    public record ItemDevuelto(Long itemVentaId, int cantidad) {
    }

    private final VentaRepository ventas;
    private final DevolucionRepository devoluciones;
    private final OperacionesDeStock operacionesDeStock;

    public Devoluciones(VentaRepository ventas, DevolucionRepository devoluciones,
            OperacionesDeStock operacionesDeStock) {
        this.ventas = ventas;
        this.devoluciones = devoluciones;
        this.operacionesDeStock = operacionesDeStock;
    }

    /**
     * Bloquea la venta antes de leer lo ya devuelto (ampliación del ADR 0003): dos devoluciones simultáneas de
     * la misma venta se ejecutan una después de la otra, y la segunda ve lo que registró la primera.
     */
    @Transactional
    public DetalleVenta registrar(Long ventaId, String motivo, List<ItemDevuelto> items) {
        Venta venta = ventas.findByIdParaActualizar(ventaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La venta no existe."));
        DetalleVenta detalle = new DetalleVenta(venta, devoluciones.findByVentaConItems(ventaId));
        Map<Long, ItemVenta> itemsDeLaVenta = venta.getItems().stream()
                .collect(Collectors.toMap(ItemVenta::getId, Function.identity()));

        List<String> problemas = new ArrayList<>();
        for (ItemDevuelto devuelto : items) {
            ItemVenta item = itemsDeLaVenta.get(devuelto.itemVentaId());
            if (item == null) {
                throw new RecursoNoEncontradoException("Una de las prendas no pertenece a esta venta.");
            }
            int disponibles = detalle.disponiblesParaDevolver(item);
            if (devuelto.cantidad() > disponibles) {
                problemas.add(descripcion(item) + ": se pueden devolver " + disponibles
                        + (disponibles == 1 ? " unidad" : " unidades") + " y se indicaron " + devuelto.cantidad() + ".");
            }
        }
        if (!problemas.isEmpty()) {
            throw new OperacionRechazadaException("No se registró la devolución: revisá las cantidades.", problemas);
        }

        Devolucion devolucion = new Devolucion(venta, motivo);
        items.forEach(devuelto -> devolucion.agregarItem(itemsDeLaVenta.get(devuelto.itemVentaId()),
                devuelto.cantidad()));
        devoluciones.save(devolucion);

        Map<Long, Variante> variantes = operacionesDeStock
                .bloquearEnOrden(items.stream()
                        .map(devuelto -> itemsDeLaVenta.get(devuelto.itemVentaId()).getVariante().getId())
                        .toList())
                .stream()
                .collect(Collectors.toMap(Variante::getId, Function.identity()));
        String motivoMovimiento = "Devolución de la venta n.º " + venta.getId() + (motivo == null ? "" : ": " + motivo);
        for (ItemDevuelto devuelto : items) {
            Variante variante = variantes.get(itemsDeLaVenta.get(devuelto.itemVentaId()).getVariante().getId());
            operacionesDeStock.reponer(variante, devuelto.cantidad(), TipoMovimiento.DEVOLUCION, motivoMovimiento);
        }

        List<Devolucion> todas = new ArrayList<>(detalle.devoluciones());
        todas.add(devolucion);
        return new DetalleVenta(venta, todas);
    }

    private static String descripcion(ItemVenta item) {
        return item.getNombrePrenda() + " " + item.getColor() + " talle " + item.getTalle();
    }
}
