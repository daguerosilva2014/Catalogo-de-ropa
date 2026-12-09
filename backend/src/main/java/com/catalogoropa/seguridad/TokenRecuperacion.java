package com.catalogoropa.seguridad;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Enlace de recuperación de contraseña: vence a los 30 minutos y se puede usar una sola vez.
 * En la base se guarda solo el hash del token; el token en sí únicamente viaja en el correo.
 */
@Entity
public class TokenRecuperacion {

    static final Duration VIGENCIA = Duration.ofMinutes(30);
    private static final int BYTES_ALEATORIOS = 32;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "administrador_id")
    private Administrador administrador;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, unique = true, length = 64)
    private String hashToken;

    @Column(nullable = false)
    private Instant venceEn;

    private Instant usadoEn;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    protected TokenRecuperacion() {
        // Requerido por JPA.
    }

    public TokenRecuperacion(Administrador administrador, String hashToken, Instant ahora) {
        this.administrador = administrador;
        this.hashToken = hashToken;
        this.creadoEn = ahora;
        this.venceEn = ahora.plus(VIGENCIA);
    }

    /** Token para el enlace: 32 bytes aleatorios en Base64 apto para URL (43 caracteres). */
    public static String generarValor() {
        byte[] bytes = new byte[BYTES_ALEATORIOS];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * SHA-256 en hexadecimal. Alcanza con un hash rápido (no BCrypt) porque el token es aleatorio
     * y largo: no se puede adivinar probando palabras de un diccionario.
     */
    public static String hashDe(String valor) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("La JVM no ofrece SHA-256", e);
        }
    }

    public boolean estaVigente(Instant ahora) {
        return usadoEn == null && ahora.isBefore(venceEn);
    }

    public void marcarUsado(Instant ahora) {
        this.usadoEn = ahora;
    }

    public Administrador getAdministrador() {
        return administrador;
    }
}
