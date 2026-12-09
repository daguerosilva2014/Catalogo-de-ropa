package com.catalogoropa.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Inicio de sesión y consulta de la sesión actual. El cierre de sesión lo resuelve Spring Security
 * (ver ConfiguracionSeguridad).
 */
@RestController
@RequestMapping("/api/acceso")
public class AccesoController {

    private final InicioDeSesion inicioDeSesion;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;

    public AccesoController(InicioDeSesion inicioDeSesion,
            SessionAuthenticationStrategy sessionAuthenticationStrategy,
            SecurityContextRepository securityContextRepository) {
        this.inicioDeSesion = inicioDeSesion;
        this.sessionAuthenticationStrategy = sessionAuthenticationStrategy;
        this.securityContextRepository = securityContextRepository;
    }

    // El máximo coincide con la columna de la base y evita registrar textos enormes en los logs.
    public record SolicitudLogin(@NotBlank @Size(max = 254) String correo, @NotBlank String contrasena) {
    }

    public record SesionActual(String correo) {
    }

    @PostMapping("/login")
    public ResponseEntity<Void> login(@Valid @RequestBody SolicitudLogin solicitud,
            HttpServletRequest request, HttpServletResponse response) {
        Authentication autenticacion = inicioDeSesion.autenticar(
                solicitud.correo(), solicitud.contrasena(), request.getRemoteAddr());

        sessionAuthenticationStrategy.onAuthentication(autenticacion, request, response);
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion);
        SecurityContextHolder.setContext(contexto);
        // Guarda la autenticación en la sesión HTTP; desde ahí la recuperan las siguientes solicitudes.
        securityContextRepository.saveContext(contexto, request, response);
        return ResponseEntity.noContent().build();
    }

    /**
     * Informa quién tiene la sesión iniciada. También genera la cookie XSRF-TOKEN, que React necesita
     * antes de enviar el primer POST (incluido el login).
     */
    @GetMapping("/sesion")
    public ResponseEntity<SesionActual> sesion(@AuthenticationPrincipal UserDetails administrador, CsrfToken csrfToken) {
        csrfToken.getToken();
        if (administrador == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(new SesionActual(administrador.getUsername()));
    }

    // Un único mensaje para correo inexistente y contraseña incorrecta: no revela qué dato falló.
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail credencialesInvalidas() {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Correo o contraseña incorrectos.");
        problema.setTitle("No se pudo iniciar sesión");
        return problema;
    }
}
