package com.catalogoropa.ventas;

import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import com.catalogoropa.comun.Telefono;
import com.catalogoropa.inventario.OperacionesDeStock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro de ventas. Cada venta y el descuento de su stock se confirman juntos o no se confirman. */
@Service
public class Ventas {

    /** Una variante y la cantidad vendida. Quien llama garantiza que no hay variantes repetidas. */
    public record ItemSolicitado(Long varianteId, int cantidad) {
    }

    private final VentaRepository ventas;
    private final OperacionesDeStock operacionesDeStock;

    public Ventas(VentaRepository ventas, OperacionesDeStock operacionesDeStock) {
        this.ventas = ventas;
        this.operacionesDeStock = operacionesDeStock;
    }

    /**
     * Bloquea las variantes, comprueba todas antes de modificar nada y recién entonces guarda la venta y
     * descuenta el stock. Si alguna variante no se puede vender, informa todos los problemas juntos.
     */
    @Transactional
    public Venta confirmar(String compradorNombre, Telefono compradorTelefono, CanalVenta canal,
            List<ItemSolicitado> items) {
        Map<Long, Variante> variantes = operacionesDeStock
                .bloquearEnOrden(items.stream().map(ItemSolicitado::varianteId).toList())
                .stream()
                .collect(Collectors.toMap(Variante::getId, Function.identity()));

        List<String> problemas = new ArrayList<>();
        for (ItemSolicitado item : items) {
            problemaDe(variantes.get(item.varianteId()), item.cantidad()).ifPresent(problemas::add);
        }
        if (!problemas.isEmpty()) {
            throw new VentaRechazadaException(problemas);
        }

        Venta venta = new Venta(compradorNombre, compradorTelefono.numero(), canal);
        items.forEach(item -> venta.agregarItem(variantes.get(item.varianteId()), item.cantidad()));
        ventas.save(venta);
        // El número de venta en el motivo permite relacionar el historial de stock con la venta.
        String motivo = "Venta n.º " + venta.getId();
        items.forEach(item -> operacionesDeStock.descontarPorVenta(variantes.get(item.varianteId()),
                item.cantidad(), motivo));
        return venta;
    }

    @Transactional(readOnly = true)
    public Venta buscar(Long id) {
        return ventas.findByIdConItems(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La venta no existe."));
    }

    private static Optional<String> problemaDe(Variante variante, int cantidad) {
        String descripcion = variante.getProducto().getNombre() + " " + variante.getColor() + " talle "
                + variante.getTalle();
        // Una prenda en borrador puede no tener precio todavía.
        if (variante.getProducto().getPrecio() == null) {
            return Optional.of(descripcion + ": la prenda no tiene precio.");
        }
        if (variante.getStock() < cantidad) {
            return Optional.of(descripcion + ": hay " + variante.getStock()
                    + (variante.getStock() == 1 ? " unidad disponible" : " unidades disponibles")
                    + " y se quieren vender " + cantidad + ".");
        }
        return Optional.empty();
    }
}
