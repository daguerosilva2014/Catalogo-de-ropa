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
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Carga, eliminación y consulta de las fotos de una prenda.
 *
 * <p>El archivo y su referencia en la base no se pueden guardar en una misma transacción, así que el orden
 * evita que una falla deje una foto a medias: al cargar, primero el archivo y después la referencia (si la
 * referencia falla, se borra el archivo); al eliminar, primero la referencia y después el archivo. Lo peor
 * que puede pasar es un archivo sin uso, que se registra en los logs. Por eso estos métodos no son
 * {@code @Transactional}: el archivo se guarda o se borra fuera de la transacción, después de saber si la
 * base confirmó el cambio.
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
    private final Publicacion publicacion;
    private final TransactionTemplate transaccion;
    private final String urlBase;

    public Fotos(FotoRepository fotos, ProductoRepository productos, VarianteRepository variantes,
            AlmacenamientoImagenes almacenamiento, Publicacion publicacion, TransactionTemplate transaccion,
            @Value("${app.imagenes.url-base}") String urlBase) {
        this.fotos = fotos;
        this.productos = productos;
        this.variantes = variantes;
        this.almacenamiento = almacenamiento;
        this.publicacion = publicacion;
        this.transaccion = transaccion;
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
        // La referencia se borra en una transacción que también comprueba que una prenda publicada no se quede
        // sin la última foto de un color. Si la comprobación falla, la transacción se deshace y el archivo queda.
        String clave = transaccion.execute(estado -> {
            Foto foto = fotos.findById(fotoId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("La foto no existe."));
            Producto producto = publicacion.bloquear(foto.getProducto().getId());
            fotos.delete(foto);
            publicacion.verificarQueSigueCompleta(producto);
            return foto.getClave();
        });
        eliminarArchivo(clave);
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
