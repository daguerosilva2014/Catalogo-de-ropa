package com.catalogoropa.seguridad;

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea la única cuenta de administrador de la primera versión.
 */
@Service
public class AltaAdministrador {

    // Comprobación básica de formato; la validez real del correo se confirma al recuperar la contraseña.
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MAXIMO_CARACTERES_CORREO = 254;

    private final AdministradorRepository administradores;
    private final PasswordEncoder passwordEncoder;

    public AltaAdministrador(AdministradorRepository administradores, PasswordEncoder passwordEncoder) {
        this.administradores = administradores;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Administrador crear(String correo, String contrasena) {
        if (administradores.count() > 0) {
            throw new AltaAdministradorRechazadaException(
                    List.of("Ya existe una cuenta de administrador; no se creó otra ni se modificó la existente."));
        }
        String correoNormalizado = correo == null ? "" : Administrador.normalizarCorreo(correo);
        if (correoNormalizado.length() > MAXIMO_CARACTERES_CORREO
                || !FORMATO_CORREO.matcher(correoNormalizado).matches()) {
            throw new AltaAdministradorRechazadaException(List.of("El correo no tiene un formato válido."));
        }
        List<String> incumplimientos = PoliticaContrasena.incumplimientos(contrasena);
        if (!incumplimientos.isEmpty()) {
            throw new AltaAdministradorRechazadaException(incumplimientos);
        }
        return administradores.save(new Administrador(correoNormalizado, passwordEncoder.encode(contrasena)));
    }
}
