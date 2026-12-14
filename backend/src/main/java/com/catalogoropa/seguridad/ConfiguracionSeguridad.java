package com.catalogoropa.seguridad;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import java.util.List;

/**
 * Reglas de acceso, sesión y CSRF del backend (ADR 0001).
 */
@Configuration
public class ConfiguracionSeguridad {

    // El comando crear-admin arranca sin servidor web: en ese modo no existe HttpSecurity
    // y las reglas HTTP no aplican.
    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository,
            SecurityContextRepository securityContextRepository, AdministradorRepository administradores)
            throws Exception {
        http
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(HttpMethod.GET, "/api/estado", "/api/acceso/sesion").permitAll()
                        // El catálogo y sus fotos son públicos.
                        .requestMatchers(HttpMethod.GET, "/api/catalogo/**", "/imagenes/**").permitAll()
                        // La consulta por WhatsApp del carrito también es pública (igual requiere el token CSRF).
                        .requestMatchers(HttpMethod.POST, "/api/catalogo/consultas").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/acceso/login", "/api/acceso/logout",
                                "/api/acceso/recuperacion", "/api/acceso/recuperacion/confirmar").permitAll()
                        .requestMatchers("/error").permitAll()
                        // Todo lo demás, incluido /api/admin/**, requiere la sesión del administrador.
                        .anyRequest().authenticated())
                // Sin sesión se responde 401; React decide si muestra la pantalla de acceso.
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                // El token viaja en la cookie legible XSRF-TOKEN y React lo devuelve en el header X-XSRF-TOKEN.
                // Se usa el manejador simple (sin la máscara XOR) porque React envía el valor tal como está en la cookie.
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                .securityContext(contexto -> contexto.securityContextRepository(securityContextRepository))
                // Se crea aquí y no como @Component para que Spring Boot no lo registre además como filtro global.
                .addFilterBefore(new FiltroVersionCredenciales(administradores), AuthorizationFilter.class)
                .logout(logout -> logout
                        .logoutUrl("/api/acceso/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // No se usan el formulario ni la autenticación básica que Spring Security trae por defecto.
                .formLogin(formulario -> formulario.disable())
                .httpBasic(basica -> basica.disable());
        return http.build();
    }

    @Bean
    CookieCsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }

    @Bean
    SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * Lo que se hace con la sesión al iniciar sesión: cambiar su id (evita la fijación de sesión)
     * y renovar el token CSRF.
     */
    @Bean
    SessionAuthenticationStrategy sessionAuthenticationStrategy(CookieCsrfTokenRepository csrfTokenRepository) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(),
                new CsrfAuthenticationStrategy(csrfTokenRepository)));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(userDetailsService);
        proveedor.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(proveedor);
    }

}
