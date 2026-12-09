package com.catalogoropa.seguridad;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Respuesta común a los límites de intentos del login y de la recuperación de contraseña.
 */
@RestControllerAdvice
public class ManejadorErroresSeguridad {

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
}
