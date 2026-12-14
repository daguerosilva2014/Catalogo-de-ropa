package com.catalogoropa.inventario;

import com.catalogoropa.catalogo.ProductoRepository;
import com.catalogoropa.catalogo.Variante;
import com.catalogoropa.catalogo.VarianteRepository;
import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Único punto del sistema que modifica el stock: cada cambio actualiza la variante y registra su movimiento
 * en la misma transacción. Los demás módulos (catálogo, ventas) usan estas operaciones.
 *
 * <p>Las operaciones sobre variantes existentes bloquean la fila de la variante mientras dura la transacción
 * (ADR 0003): si dos llegan a la vez, la segunda espera y calcula sobre el stock que dejó la primera.
 */
@Service
public class OperacionesDeStock {

    static final int MOVIMIENTOS_POR_PAGINA = 50;

    private final MovimientoStockRepository movimientos;
    private final VarianteRepository variantes;
    private final ProductoRepository productos;

    public OperacionesDeStock(MovimientoStockRepository movimientos, VarianteRepository variantes,
            ProductoRepository productos) {
        this.movimientos = movimientos;
        this.variantes = variantes;
        this.productos = productos;
    }

    /**
     * Registra las unidades con las que se crea una variante. Debe llamarse dentro de la transacción que
     * crea la variante: como todavía nadie más la conoce, no hace falta bloquearla. Una carga de 0 no
     * cambia nada y no genera movimiento.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarCargaInicial(Variante variante, int cantidad) {
        if (cantidad == 0) {
            return;
        }
        variante.cambiarStock(cantidad);
        movimientos.save(new MovimientoStock(variante, TipoMovimiento.CARGA_INICIAL, cantidad, cantidad, null));
    }

    /** Suma unidades que ingresaron (por ejemplo, mercadería nueva). */
    @Transactional
    public MovimientoStock registrarIngreso(Long varianteId, int cantidad) {
        Variante variante = bloquear(varianteId);
        int resultante = variante.getStock() + cantidad;
        variante.cambiarStock(resultante);
        return movimientos.save(new MovimientoStock(variante, TipoMovimiento.INGRESO, cantidad, resultante, null));
    }

    /**
     * Corrige el stock a la cantidad real contada. Exige motivo y rechaza un ajuste que no cambia nada:
     * no corregiría ningún error y solo agregaría ruido al historial.
     */
    @Transactional
    public MovimientoStock registrarAjuste(Long varianteId, int cantidadFinal, String motivo) {
        Variante variante = bloquear(varianteId);
        int cambio = cantidadFinal - variante.getStock();
        if (cambio == 0) {
            throw new ConflictoException("El stock ya es " + cantidadFinal + ": el ajuste no cambiaría nada.");
        }
        variante.cambiarStock(cantidadFinal);
        return movimientos.save(new MovimientoStock(variante, TipoMovimiento.AJUSTE, cambio, cantidadFinal,
                motivo.trim()));
    }

    /**
     * Bloquea varias variantes en orden ascendente de id, para que dos operaciones que comparten variantes no
     * queden esperándose mutuamente (ADR 0003). Los bloqueos duran hasta el final de la transacción de quien llama.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public List<Variante> bloquearEnOrden(Collection<Long> varianteIds) {
        return varianteIds.stream().sorted().distinct().map(this::bloquear).toList();
    }

    /** Descuenta unidades vendidas de una variante ya bloqueada. Quien llama comprobó antes que alcanzan. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void descontarPorVenta(Variante variante, int cantidad, String motivo) {
        int resultante = variante.getStock() - cantidad;
        variante.cambiarStock(resultante);
        movimientos.save(new MovimientoStock(variante, TipoMovimiento.VENTA, -cantidad, resultante, motivo));
    }

    /** Devuelve unidades al stock de una variante ya bloqueada (devoluciones y anulaciones de ventas). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void reponer(Variante variante, int cantidad, TipoMovimiento tipo, String motivo) {
        int resultante = variante.getStock() + cantidad;
        variante.cambiarStock(resultante);
        movimientos.save(new MovimientoStock(variante, tipo, cantidad, resultante, motivo));
    }

    /** Movimientos de todas las variantes de una prenda, del más reciente al más antiguo. */
    @Transactional(readOnly = true)
    public Page<MovimientoStock> historialDeProducto(Long productoId, int pagina) {
        if (!productos.existsById(productoId)) {
            throw new RecursoNoEncontradoException("La prenda no existe.");
        }
        return movimientos.findByProducto(productoId, PageRequest.of(pagina, MOVIMIENTOS_POR_PAGINA));
    }

    @Transactional(readOnly = true)
    public boolean tieneMovimientos(Variante variante) {
        return movimientos.existsByVariante(variante);
    }

    private Variante bloquear(Long varianteId) {
        return variantes.findByIdParaActualizarStock(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La variante no existe."));
    }
}
