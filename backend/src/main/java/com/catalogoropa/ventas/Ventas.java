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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Registro de ventas. Cada venta y el descuento de su stock se confirman juntos o no se confirman. */
@Service
public class Ventas {

    static final int VENTAS_POR_PAGINA = 50;

    /** Una variante y la cantidad vendida. Quien llama garantiza que no hay variantes repetidas. */
    public record ItemSolicitado(Long varianteId, int cantidad) {
    }

    private final VentaRepository ventas;
    private final DevolucionRepository devoluciones;
    private final OperacionesDeStock operacionesDeStock;

    public Ventas(VentaRepository ventas, DevolucionRepository devoluciones, OperacionesDeStock operacionesDeStock) {
        this.ventas = ventas;
        this.devoluciones = devoluciones;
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
            throw new OperacionRechazadaException("No se registró la venta: revisá las prendas indicadas.",
                    problemas);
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
    public DetalleVenta buscar(Long id) {
        Venta venta = ventas.findByIdConItems(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La venta no existe."));
        return new DetalleVenta(venta, devoluciones.findByVentaConItems(id));
    }

    /**
     * Bloquea la venta (SELECT ... FOR UPDATE) y recién después lee sus devoluciones, dentro de la transacción de
     * quien llama (ampliación del ADR 0003). Así dos devoluciones o anulaciones de la misma venta se ejecutan una
     * después de la otra, y la segunda ve lo que registró la primera.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public DetalleVenta bloquearConDevoluciones(Long id) {
        Venta venta = ventas.findByIdParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("La venta no existe."));
        return new DetalleVenta(venta, devoluciones.findByVentaConItems(id));
    }

    /**
     * Ventas de la más reciente a la más antigua. El texto buscado se compara con el nombre del comprador y,
     * si tiene dígitos, con su teléfono: "11 2345" encuentra "+5491123456789". Sin texto, lista todas.
     */
    @Transactional(readOnly = true)
    public Page<VentaResumen> listar(String buscar, int pagina) {
        String texto = buscar == null ? "" : buscar.strip().toLowerCase();
        String patronNombre = "%" + escaparParaLike(texto) + "%";
        String digitos = texto.replaceAll("\\D", "");
        // Sin dígitos se reutiliza el patrón del nombre: no coincide con ningún teléfono, salvo si está vacío.
        String patronTelefono = digitos.isEmpty() ? patronNombre : "%" + digitos + "%";
        return ventas.buscar(patronNombre, patronTelefono, PageRequest.of(pagina, VENTAS_POR_PAGINA));
    }

    // Un "%" o "_" escrito por el usuario se busca literalmente, no como comodín.
    private static String escaparParaLike(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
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
