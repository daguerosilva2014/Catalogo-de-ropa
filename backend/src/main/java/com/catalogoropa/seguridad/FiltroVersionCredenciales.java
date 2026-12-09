package com.catalogoropa.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Descarta las sesiones creadas antes del último cambio de contraseña (ADR 0001).
 *
 * <p>No responde directamente: invalida la sesión y continúa sin autenticación. Así las rutas privadas
 * responden 401 como cualquier solicitud sin sesión, y las públicas (por ejemplo el login) siguen funcionando.
 */
public class FiltroVersionCredenciales extends OncePerRequestFilter {

    private final AdministradorRepository administradores;

    public FiltroVersionCredenciales(AdministradorRepository administradores) {
        this.administradores = administradores;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof AdministradorAutenticado sesion
                && !sigueVigente(sesion)) {
            SecurityContextHolder.clearContext();
            HttpSession httpSession = request.getSession(false);
            if (httpSession != null) {
                httpSession.invalidate();
            }
        }
        chain.doFilter(request, response);
    }

    private boolean sigueVigente(AdministradorAutenticado sesion) {
        return administradores.findByCorreo(sesion.getUsername())
                .map(admin -> admin.getVersionCredenciales() == sesion.getVersionCredenciales())
                .orElse(false);
    }
}
