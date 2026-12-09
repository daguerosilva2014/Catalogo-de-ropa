package com.catalogoropa.seguridad;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Le indica a Spring Security cómo obtener el administrador y su hash a partir del correo.
 */
@Service
public class AdministradorUserDetailsService implements UserDetailsService {

    private final AdministradorRepository administradores;

    public AdministradorUserDetailsService(AdministradorRepository administradores) {
        this.administradores = administradores;
    }

    @Override
    public UserDetails loadUserByUsername(String correo) {
        return administradores.findByCorreo(Administrador.normalizarCorreo(correo))
                .map(AdministradorAutenticado::new)
                // Spring Security transforma esta excepción en "credenciales inválidas", sin revelar si el correo existe.
                .orElseThrow(() -> new UsernameNotFoundException("Administrador inexistente"));
    }
}
