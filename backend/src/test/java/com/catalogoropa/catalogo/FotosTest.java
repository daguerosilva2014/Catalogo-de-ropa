package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Qué pasa cuando falla una de las dos partes de una foto (el archivo o su referencia en la base). Se usan
 * dobles de prueba porque esas fallas no se pueden provocar de forma confiable con la base real.
 */
class FotosTest {

    private final FotoRepository fotoRepository = mock(FotoRepository.class);
    private final ProductoRepository productoRepository = mock(ProductoRepository.class);
    private final VarianteRepository varianteRepository = mock(VarianteRepository.class);
    private final AlmacenamientoImagenes almacenamiento = mock(AlmacenamientoImagenes.class);
    // Con un administrador de transacciones simulado, el TransactionTemplate solo ejecuta el código recibido.
    private final Fotos fotos = new Fotos(fotoRepository, productoRepository, varianteRepository, almacenamiento,
            mock(Publicacion.class), new TransactionTemplate(mock(PlatformTransactionManager.class)), "/imagenes/");
    private final Producto remera = new Producto("Remera", null, null, null);

    @BeforeEach
    void prepararPrenda() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(remera));
        when(varianteRepository.findByProducto(remera)).thenReturn(List.of());
        when(fotoRepository.findByProducto(remera)).thenReturn(List.of());
    }

    @Test
    void siFallaGuardarLaReferenciaSeBorraElArchivoYaGuardado() {
        when(fotoRepository.save(any())).thenThrow(new DataAccessResourceFailureException("base caída"));

        assertThatThrownBy(() -> fotos.cargar(1L, "Negro", TipoImagenTest.JPEG))
                .isInstanceOf(DataAccessResourceFailureException.class);

        ArgumentCaptor<String> clave = ArgumentCaptor.forClass(String.class);
        verify(almacenamiento).guardar(clave.capture(), eq(TipoImagenTest.JPEG));
        verify(almacenamiento).eliminar(clave.getValue());
    }

    @Test
    void siFallaGuardarElArchivoNoSeGuardaLaReferencia() {
        doThrow(new UncheckedIOException(new IOException("disco lleno")))
                .when(almacenamiento).guardar(anyString(), any());

        assertThatThrownBy(() -> fotos.cargar(1L, "Negro", TipoImagenTest.JPEG))
                .isInstanceOf(UncheckedIOException.class);

        verify(fotoRepository, never()).save(any());
    }

    @Test
    void siNoSePuedeBorrarElArchivoLaFotoIgualQuedaEliminada() {
        Foto foto = new Foto(remera, "Negro", "clave.jpg", "image/jpeg");
        when(fotoRepository.findById(7L)).thenReturn(Optional.of(foto));
        doThrow(new UncheckedIOException(new IOException("sin permiso")))
                .when(almacenamiento).eliminar("clave.jpg");

        // No lanza: el archivo queda sin uso y se registra en los logs.
        fotos.eliminar(7L);

        verify(fotoRepository).delete(foto);
    }
}
