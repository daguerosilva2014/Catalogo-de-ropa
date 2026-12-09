package com.catalogoropa.catalogo;

import com.catalogoropa.comun.RecursoNoEncontradoException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Carga, eliminación y consulta de las fotos de una prenda.
 *
 * <p>El archivo y su referencia en la base no se pueden guardar en una misma transacción, así que el orden
 * evita que una falla deje una foto a medias: al cargar, primero el archivo y después la referencia (si la
 * referencia falla, se borra el archivo); al eliminar, primero la referencia y después el archivo. Lo peor
 * que puede pasar es un archivo sin uso, que se registra en los logs. Por eso estos métodos no son
 * {@code @Transactional}: cada operación del repositorio confirma su propia transacción, y una falla al
 * confirmar se detecta dentro del {@code try}.
 */
@Service
public class Fotos {

    private static final Logger log = LoggerFactory.getLogger(Fotos.class);

    // Agrupadas por color y, dentro de cada color, en el orden en que se cargaron.
    private static final Comparator<Foto> POR_COLOR_Y_CARGA = Comparator
            .comparing((Foto f) -> f.getColor().toLowerCase(Locale.ROOT))
            .thenComparing(Foto::getId);

    private final FotoRepository fotos;
    private final ProductoRepository productos;
    private final VarianteRepository variantes;
    private final AlmacenamientoImagenes almacenamiento;
    private final String urlBase;

    public Fotos(FotoRepository fotos, ProductoRepository productos, VarianteRepository variantes,
            AlmacenamientoImagenes almacenamiento, @Value("${app.imagenes.url-base}") String urlBase) {
        this.fotos = fotos;
        this.productos = productos;
        this.variantes = variantes;
        this.almacenamiento = almacenamiento;
        this.urlBase = urlBase;
    }

    public List<Foto> deProducto(Producto producto) {
        return fotos.findByProducto(producto).stream().sorted(POR_COLOR_Y_CARGA).toList();
    }

    /** Dirección pública de la imagen, para mostrarla en el navegador. */
    public String url(Foto foto) {
        return urlBase + foto.getClave();
    }

    public Foto cargar(Long productoId, String color, byte[] contenido) {
        Producto producto = productos.findById(productoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La prenda no existe."));
        TipoImagen tipo = TipoImagen.detectar(contenido).orElseThrow(ImagenNoAdmitidaException::new);
        String colorFinal = colorDeLaPrenda(producto, color);
        String clave = UUID.randomUUID() + "." + tipo.extension();

        almacenamiento.guardar(clave, contenido);
        try {
            return fotos.save(new Foto(producto, colorFinal, clave, tipo.tipoContenido()));
        } catch (RuntimeException e) {
            eliminarArchivo(clave);
            throw e;
        }
    }

    public void eliminar(Long fotoId) {
        Foto foto = fotos.findById(fotoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("La foto no existe."));
        fotos.delete(foto);
        eliminarArchivo(foto.getClave());
    }

    // Si la prenda ya tiene ese color (en una variante o en otra foto) con otras mayúsculas, se usa la forma
    // existente, igual que al crear variantes.
    private String colorDeLaPrenda(Producto producto, String color) {
        return Stream.concat(
                        variantes.findByProducto(producto).stream().map(Variante::getColor),
                        fotos.findByProducto(producto).stream().map(Foto::getColor))
                .filter(c -> Variantes.mismoColor(c, color))
                .findFirst()
                .orElse(color.trim());
    }

    private void eliminarArchivo(String clave) {
        try {
            almacenamiento.eliminar(clave);
        } catch (RuntimeException e) {
            log.warn("No se pudo borrar el archivo de imagen {}; queda sin uso.", clave, e);
        }
    }
}
