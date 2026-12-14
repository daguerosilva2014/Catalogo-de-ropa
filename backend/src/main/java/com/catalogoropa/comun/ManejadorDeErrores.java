package com.catalogoropa.comun;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.TypeMismatchException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Respuestas de error comunes a toda la API, en formato ProblemDetail (RFC 9457) y en español.
 *
 * <p>Extiende el manejador de Spring, que ya convierte los errores de MVC en ProblemDetail; solo se
 * reemplazan los mensajes que el frontend muestra al usuario. Al existir esta clase, Spring Boot no
 * registra su propio manejador.
 */
@RestControllerAdvice
public class ManejadorDeErrores extends ResponseEntityExceptionHandler {

    private final DataSize tamanoMaximoArchivo;

    public ManejadorDeErrores(@Value("${spring.servlet.multipart.max-file-size}") DataSize tamanoMaximoArchivo) {
        this.tamanoMaximoArchivo = tamanoMaximoArchivo;
    }

    /** Un dato del cuerpo no cumple sus validaciones: se informa cada campo con su mensaje. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            // Si un campo tiene varios errores, alcanza con mostrar el primero. Un valor que no se pudo convertir
            // (por ejemplo, texto en un número o un talle inexistente) trae un mensaje técnico en inglés.
            String mensaje = error.isBindingFailure() ? "El valor no es válido." : error.getDefaultMessage();
            campos.putIfAbsent(error.getField(), mensaje);
        }
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Revisá los datos ingresados.");
        problema.setTitle("Datos inválidos");
        problema.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(problema);
    }

    /** El cuerpo no es JSON válido o un valor no tiene el tipo esperado (por ejemplo, texto en un número). */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "La solicitud no tiene un formato válido.");
        problema.setTitle("Datos inválidos");
        return ResponseEntity.badRequest().body(problema);
    }

    /** Un valor de la ruta o de los parámetros no tiene el tipo esperado, por ejemplo /categorias/abc. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "La solicitud no tiene un formato válido.");
        problema.setTitle("Datos inválidos");
        return ResponseEntity.badRequest().body(problema);
    }

    /** El archivo supera spring.servlet.multipart.max-file-size; Spring lo rechaza antes de llegar al controlador. */
    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE,
                "El archivo pesa más de " + tamanoMaximoArchivo.toMegabytes() + " MB.");
        problema.setTitle("Archivo demasiado grande");
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(problema);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ProblemDetail noEncontrado(RecursoNoEncontradoException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problema.setTitle("No encontrado");
        return problema;
    }

    /** Límites de intentos: login, recuperación de contraseña y consultas por WhatsApp. */
    @ExceptionHandler(DemasiadosIntentosException.class)
    ResponseEntity<ProblemDetail> demasiadosIntentos(DemasiadosIntentosException e) {
        long segundos = Math.max(1, (e.getEspera().toMillis() + 999) / 1000);
        long minutos = (segundos + 59) / 60;
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                "Se superó la cantidad de intentos. Volvé a intentar en " + minutos
                        + (minutos == 1 ? " minuto." : " minutos."));
        problema.setTitle("Demasiados intentos");
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(segundos))
                .body(problema);
    }

    @ExceptionHandler(ConflictoException.class)
    ProblemDetail conflicto(ConflictoException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problema.setTitle("No se pudo completar la operación");
        return problema;
    }
}
