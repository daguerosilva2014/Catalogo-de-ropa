package com.catalogoropa.catalogo;

import com.catalogoropa.comun.ConflictoException;
import com.catalogoropa.comun.RecursoNoEncontradoException;
import com.catalogoropa.inventario.OperacionesDeStock;
import java.util.Comparator;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Alta, eliminación y consulta de variantes, y renombre de los colores de una prenda. */
@Service
public class Variantes {

    // Primero por color y, dentro de cada color, en el orden de los talles (S, M, L, XL, XXL).
    private static final Comparator<Variante> POR_COLOR_Y_TALLE = Comparator
            .comparing((Variante v) -> v.getColor().toLowerCase(Locale.ROOT))
            .thenComparing(Variante::getTalle);

    private final VarianteRepository variantes;
    private final ProductoRepository productos;
    private final OperacionesDeStock operacionesDeStock;
    private final FotoRepository fotos;
    private final Publicacion publicacion;

    public Variantes(VarianteRepository variantes, ProductoRepository productos,
            OperacionesDeStock operacionesDeStock, FotoRepository fotos, Publicacion publicacion) {
        this.variantes = variantes;
        this.productos = productos;
        this.operacionesDeStock = operacionesDeStock;
        this.fotos = fotos;
        this.publicacion = publicacion;
    }

    @Transactional(readOnly = true)
    public List<Variante> deProducto(Producto producto) {
        return variantes.findByProducto(producto).stream().sorted(POR_COLOR_Y_TALLE).toList();
    }

    /** Crea la variante y registra su stock inicial en la misma transacción. */
    @Transactional
    public Variante crear(Long productoId, Talle talle, String color, int stockInicial) {
        // En una prenda publicada, el color de la variante nueva ya debe tener fotos.
        Producto producto = publicacion.bloquear(productoId);
        List<Variante> existentes = variantes.findByProducto(producto);
        // Si la prenda ya tiene ese color (en otra variante o en una foto) escrito con otras mayúsculas, se usa
        // la forma existente: así "negro" y "Negro" se muestran agrupados como un único color.
        String colorFinal = Stream.concat(existentes.stream().map(Variante::getColor),
                        fotos.findByProducto(producto).stream().map(Foto::getColor))
                .filter(c -> mismoColor(c, color))
                .findFirst()
                .orElse(color.trim());

        String duplicada = "La prenda ya tiene la variante " + colorFinal + " talle " + talle + ".";
        if (existentes.stream().anyMatch(v -> v.getTalle() == talle && mismoColor(v.getColor(), colorFinal))) {
            throw new ConflictoException(duplicada);
        }

        Variante variante;
        try {
            variante = variantes.saveAndFlush(new Variante(producto, talle, colorFinal));
        } catch (DataIntegrityViolationException e) {
            // Dos altas simultáneas de la misma variante: el índice único de la base rechaza la segunda.
            throw new ConflictoException(duplicada);
        }
        publicacion.verificarQueSigueCompleta(producto);
        operacionesDeStock.registrarCargaInicial(variante, stockInicial);
        return variante;
    }

    @Transactional
    public void eliminar(Long varianteId) {
        Variante variante = variantes.findById(varianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La variante no existe."));
        // Una prenda publicada no puede quedarse sin variantes.
        Producto producto = publicacion.bloquear(variante.getProducto().getId());
        if (operacionesDeStock.tieneMovimientos(variante)) {
            throw new ConflictoException("No se puede eliminar la variante " + variante.getColor() + " talle "
                    + variante.getTalle() + " porque tiene movimientos de stock. Si no la vas a vender más, "
                    + "ajustá su stock a 0.");
        }
        variantes.delete(variante);
        publicacion.verificarQueSigueCompleta(producto);
    }

    /**
     * Cambia el nombre de un color en todas las variantes y fotos de la prenda (por ejemplo, para corregir un
     * error). El color puede existir solo en fotos, si se cargaron antes que sus variantes.
     *
     * <p>No puede dejar incompleta una prenda publicada: las variantes y las fotos del color cambian juntas.
     */
    @Transactional
    public void renombrarColor(Long productoId, String actual, String nuevo) {
        Producto producto = buscarProducto(productoId);
        String nuevoLimpio = nuevo.trim();
        List<Variante> existentes = variantes.findByProducto(producto);
        List<Variante> aRenombrar = existentes.stream().filter(v -> mismoColor(v.getColor(), actual)).toList();
        List<Foto> fotosARenombrar = fotos.findByProducto(producto).stream()
                .filter(f -> mismoColor(f.getColor(), actual)).toList();
        if (aRenombrar.isEmpty() && fotosARenombrar.isEmpty()) {
            throw new RecursoNoEncontradoException("La prenda no tiene el color «" + actual.trim() + "».");
        }

        // Renombrar "Negro" a "Azul" no puede dejar dos variantes azules del mismo talle.
        List<Variante> otras = existentes.stream().filter(v -> !aRenombrar.contains(v)).toList();
        for (Variante variante : aRenombrar) {
            boolean repetida = otras.stream()
                    .anyMatch(o -> o.getTalle() == variante.getTalle() && mismoColor(o.getColor(), nuevoLimpio));
            if (repetida) {
                throw new ConflictoException("No se puede renombrar: la prenda ya tiene la variante "
                        + nuevoLimpio + " talle " + variante.getTalle() + ".");
            }
        }
        aRenombrar.forEach(v -> v.renombrarColor(nuevoLimpio));
        fotosARenombrar.forEach(f -> f.renombrarColor(nuevoLimpio));
    }

    private Producto buscarProducto(Long id) {
        return productos.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("La prenda no existe."));
    }

    // Los colores se comparan sin distinguir mayúsculas ni espacios sobrantes, igual que el índice de la base.
    static boolean mismoColor(String a, String b) {
        return a.trim().equalsIgnoreCase(b.trim());
    }
}
