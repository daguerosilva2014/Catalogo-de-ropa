package com.catalogoropa.seguridad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Locale;

@Entity
public class Administrador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 254)
    private String correo;

    @Column(nullable = false, length = 100)
    private String hashContrasena;

    // Se incrementa al cambiar la contraseña para invalidar las sesiones abiertas (ADR 0001).
    @Column(nullable = false)
    private int versionCredenciales;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    protected Administrador() {
        // Requerido por JPA.
    }

    public Administrador(String correo, String hashContrasena) {
        this.correo = normalizarCorreo(correo);
        this.hashContrasena = hashContrasena;
        this.versionCredenciales = 0;
        this.creadoEn = Instant.now();
    }

    // Los correos se guardan en minúsculas para que "Admin@x.com" y "admin@x.com" sean la misma cuenta.
    public static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    /** Guarda el nuevo hash e invalida las sesiones abiertas con la contraseña anterior. */
    public void cambiarContrasena(String nuevoHash) {
        this.hashContrasena = nuevoHash;
        this.versionCredenciales++;
    }

    public Long getId() {
        return id;
    }

    public String getCorreo() {
        return correo;
    }

    public String getHashContrasena() {
        return hashContrasena;
    }

    public int getVersionCredenciales() {
        return versionCredenciales;
    }

    public Instant getCreadoEn() {
        return creadoEn;
    }
}
