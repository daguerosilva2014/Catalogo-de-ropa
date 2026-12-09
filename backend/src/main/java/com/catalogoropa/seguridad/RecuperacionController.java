package com.catalogoropa.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recuperación de la contraseña del administrador mediante un enlace enviado por correo.
 */
@RestController
@RequestMapping("/api/acceso/recuperacion")
public class RecuperacionController {

    static final String MENSAJE_PEDIDO_RECIBIDO = "Si el correo corresponde a una cuenta, recibirás un enlace "
            + "en unos minutos. Si no llega, volvé a intentarlo.";

    private final RecuperacionContrasena recuperacion;

    public RecuperacionController(RecuperacionContrasena recuperacion) {
        this.recuperacion = recuperacion;
    }

    public record SolicitudRecuperacion(@NotBlank @Size(max = 254) String correo) {
    }

    // El token generado tiene 43 caracteres; el máximo solo evita procesar textos enormes.
    public record ConfirmacionRecuperacion(@NotBlank @Size(max = 100) String token, @NotNull String nuevaContrasena) {
    }

    public record PedidoRecibido(String mensaje) {
    }

    /** Responde siempre lo mismo, exista o no la cuenta y se envíe o no el correo. */
    @PostMapping
    public ResponseEntity<PedidoRecibido> solicitar(@Valid @RequestBody SolicitudRecuperacion solicitud,
            HttpServletRequest request) {
        recuperacion.solicitar(solicitud.correo(), request.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new PedidoRecibido(MENSAJE_PEDIDO_RECIBIDO));
    }

    @PostMapping("/confirmar")
    public ResponseEntity<Void> confirmar(@Valid @RequestBody ConfirmacionRecuperacion confirmacion,
            HttpServletRequest request) {
        recuperacion.confirmar(confirmacion.token(), confirmacion.nuevaContrasena(), request.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(EnlaceRecuperacionInvalidoException.class)
    ProblemDetail enlaceInvalido() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "El enlace no es válido, venció o ya se usó. Pedí uno nuevo.");
        problema.setTitle("Enlace de recuperación inválido");
        return problema;
    }

    @ExceptionHandler(ContrasenaInvalidaException.class)
    ProblemDetail contrasenaInvalida(ContrasenaInvalidaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,
                "La contraseña no cumple los requisitos.");
        problema.setTitle("Contraseña inválida");
        problema.setProperty("errores", e.getIncumplimientos());
        return problema;
    }
}
