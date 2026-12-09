package com.catalogoropa.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Fotos de una prenda. Requiere la sesión del administrador. El límite de 5 MB lo aplica Spring al recibir
 * el archivo (spring.servlet.multipart.max-file-size) y responde 413.
 */
@RestController
@RequestMapping("/api/admin")
public class FotoController {

    private final Fotos fotos;

    public FotoController(Fotos fotos) {
        this.fotos = fotos;
    }

    /** Llega como multipart/form-data, el formato con el que el navegador envía archivos. */
    public record SolicitudFoto(@NotBlank @Size(max = 30) String color, @NotNull MultipartFile archivo) {
    }

    public record FotoRespuesta(Long id, String color, String url) {
    }

    @PostMapping(path = "/productos/{productoId}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FotoRespuesta cargar(@PathVariable Long productoId, @Valid SolicitudFoto solicitud) throws IOException {
        Foto foto = fotos.cargar(productoId, solicitud.color(), solicitud.archivo().getBytes());
        return new FotoRespuesta(foto.getId(), foto.getColor(), fotos.url(foto));
    }

    @DeleteMapping("/fotos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        fotos.eliminar(id);
    }

    @ExceptionHandler(ImagenNoAdmitidaException.class)
    ProblemDetail imagenNoAdmitida(ImagenNoAdmitidaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, e.getMessage());
        problema.setTitle("Archivo no admitido");
        return problema;
    }
}
