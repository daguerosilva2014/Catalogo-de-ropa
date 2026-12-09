package com.catalogoropa.seguridad;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * El administrador tal como lo guarda Spring Security en la sesión. Además del correo, conserva la versión
 * de credenciales con la que inició sesión, para detectar después si la contraseña cambió (ADR 0001).
 */
public class AdministradorAutenticado extends User {

    private final int versionCredenciales;

    public AdministradorAutenticado(Administrador administrador) {
        super(administrador.getCorreo(), administrador.getHashContrasena(),
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        this.versionCredenciales = administrador.getVersionCredenciales();
    }

    public int getVersionCredenciales() {
        return versionCredenciales;
    }
}
