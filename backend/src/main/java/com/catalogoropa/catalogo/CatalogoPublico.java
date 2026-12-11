package com.catalogoropa.catalogo;

import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lo que ve un cliente en el catálogo: solo prendas publicadas.
 *
 * <p>Los filtros se aplican en Java sobre las prendas publicadas, que se leen con tres consultas (prendas,
 * variantes y fotos) en lugar de una por prenda. Para el tamaño de catálogo de un emprendimiento es lo más
 * simple; si creciera mucho, convendría filtrar y paginar en la consulta SQL.
 */
@Service
public class CatalogoPublico {

    /** Filtros opcionales del catálogo: un valor {@code null} significa «sin filtrar». */
    public record Filtros(Long categoriaId, BigDecimal precioMin, BigDecimal precioMax, Talle talle) {
    }

    /** Una prenda publicada con sus variantes y fotos (ordenadas por id: la primera foto es la de portada). */
    public record PrendaPublica(Producto producto, List<Variante> variantes, List<Foto> fotos) {

        /** Agotada: ninguna variante tiene unidades. */
        public boolean sinStock() {
            return variantes.stream().noneMatch(v -> v.getStock() > 0);
        }

        boolean tieneDisponible(Talle talle) {
            return variantes.stream().anyMatch(v -> v.getTalle() == talle && v.getStock() > 0);
        }
    }

    private final ProductoRepository productos;
    private final VarianteRepository variantes;
    private final FotoRepository fotos;

    public CatalogoPublico(ProductoRepository productos, VarianteRepository variantes, FotoRepository fotos) {
        this.productos = productos;
        this.variantes = variantes;
        this.fotos = fotos;
    }

    /** Las categorías que tienen al menos una prenda publicada, por nombre. */
    @Transactional(readOnly = true)
    public List<Categoria> categorias() {
        return publicadas().stream()
                .map(Producto::getCategoria)
                // Una prenda publicada siempre tiene categoría; el filtro solo protege ante datos inesperados.
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(Categoria::getId, c -> c, (a, b) -> a))
                .values().stream()
                .sorted(Comparator.comparing((Categoria c) -> c.getNombre().toLowerCase(Locale.ROOT)))
                .toList();
    }

    /** Las prendas publicadas que cumplen todos los filtros, de la más nueva a la más antigua. */
    @Transactional(readOnly = true)
    public List<PrendaPublica> listar(Filtros filtros) {
        return conVariantesYFotos(publicadas()).stream()
                .filter(prenda -> cumple(prenda, filtros))
                .toList();
    }

    @Transactional(readOnly = true)
    public PrendaPublica detalle(Long productoId) {
        Producto producto = productos.findByIdConCategoria(productoId)
                .filter(Producto::estaPublicado)
                // Un borrador o una prenda despublicada responde igual que una inexistente.
                .orElseThrow(() -> new RecursoNoEncontradoException("La prenda no existe."));
        return conVariantesYFotos(List.of(producto)).get(0);
    }

    private List<Producto> publicadas() {
        return productos.findByEstadoConCategoria(EstadoPublicacion.PUBLICADO);
    }

    private List<PrendaPublica> conVariantesYFotos(List<Producto> prendas) {
        if (prendas.isEmpty()) {
            return List.of();
        }
        Map<Long, List<Variante>> variantesPorPrenda = variantes.findByProductoIn(prendas).stream()
                .collect(Collectors.groupingBy(v -> v.getProducto().getId()));
        Map<Long, List<Foto>> fotosPorPrenda = fotos.findByProductoIn(prendas).stream()
                .sorted(Comparator.comparing(Foto::getId))
                .collect(Collectors.groupingBy(f -> f.getProducto().getId(), LinkedHashMap::new, Collectors.toList()));
        return prendas.stream()
                .map(p -> new PrendaPublica(p,
                        variantesPorPrenda.getOrDefault(p.getId(), List.of()),
                        fotosPorPrenda.getOrDefault(p.getId(), List.of())))
                .toList();
    }

    private static boolean cumple(PrendaPublica prenda, Filtros filtros) {
        Producto producto = prenda.producto();
        if (filtros.categoriaId() != null
                && (producto.getCategoria() == null || !producto.getCategoria().getId().equals(filtros.categoriaId()))) {
            return false;
        }
        if (filtros.precioMin() != null && producto.getPrecio().compareTo(filtros.precioMin()) < 0) {
            return false;
        }
        if (filtros.precioMax() != null && producto.getPrecio().compareTo(filtros.precioMax()) > 0) {
            return false;
        }
        return filtros.talle() == null || prenda.tieneDisponible(filtros.talle());
    }
}
