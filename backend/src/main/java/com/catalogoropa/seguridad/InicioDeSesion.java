package com.catalogoropa.seguridad;

import static com.catalogoropa.seguridad.DatosDeRegistro.correoEnmascarado;
import static com.catalogoropa.seguridad.DatosDeRegistro.sinCaracteresDeControl;

import com.catalogoropa.comun.DemasiadosIntentosException;
import com.catalogoropa.comun.LimitadorDeIntentos;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Verifica las credenciales del administrador aplicando el límite de intentos fallidos
 * y registra cada intento en los logs sin datos sensibles.
 */
@Service
public class InicioDeSesion {

    private static final Logger log = LoggerFactory.getLogger(InicioDeSesion.class);

    static final int MAXIMO_FALLOS_POR_CORREO = 5;
    static final int MAXIMO_FALLOS_POR_IP = 20;
    static final Duration VENTANA = Duration.ofMinutes(15);

    private final AuthenticationManager authenticationManager;
    private final LimitadorDeIntentos fallosPorCorreo;
    private final LimitadorDeIntentos fallosPorIp;

    public InicioDeSesion(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
        this.fallosPorCorreo = new LimitadorDeIntentos(MAXIMO_FALLOS_POR_CORREO, VENTANA, Clock.systemUTC());
        this.fallosPorIp = new LimitadorDeIntentos(MAXIMO_FALLOS_POR_IP, VENTANA, Clock.systemUTC());
    }

    public Authentication autenticar(String correo, String contrasena, String ip) {
        String correoNormalizado = Administrador.normalizarCorreo(correo);
        String ipRegistrada = sinCaracteresDeControl(ip);

        Duration espera = mayor(fallosPorCorreo.tiempoDeEspera(correoNormalizado), fallosPorIp.tiempoDeEspera(ip));
        if (!espera.isZero()) {
            // No se verifica la contraseña: así un atacante no puede seguir probando mientras dura el bloqueo.
            log.warn("Inicio de sesión rechazado por límite de intentos: correo={} ip={}",
                    correoEnmascarado(correoNormalizado), ipRegistrada);
            throw new DemasiadosIntentosException(espera);
        }

        try {
            Authentication autenticacion = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(correoNormalizado, contrasena));
            fallosPorCorreo.reiniciar(correoNormalizado);
            log.info("Inicio de sesión exitoso: correo={} ip={}", correoEnmascarado(correoNormalizado), ipRegistrada);
            return autenticacion;
        } catch (AuthenticationException e) {
            fallosPorCorreo.registrarFallo(correoNormalizado);
            fallosPorIp.registrarFallo(ip);
            log.warn("Inicio de sesión fallido: correo={} ip={}", correoEnmascarado(correoNormalizado), ipRegistrada);
            throw e;
        }
    }

    /** Solo para pruebas: el estado en memoria se comparte entre los tests de un mismo contexto de Spring. */
    void reiniciarLimites() {
        fallosPorCorreo.vaciar();
        fallosPorIp.vaciar();
    }

    private static Duration mayor(Duration a, Duration b) {
        return a.compareTo(b) >= 0 ? a : b;
    }
}
