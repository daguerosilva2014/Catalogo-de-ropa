package com.catalogoropa.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Separada de ConfiguracionSeguridad porque el hash también se usa en el comando crear-admin,
 * que se ejecuta sin servidor web.
 */
@Configuration
public class ConfiguracionContrasenas {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
