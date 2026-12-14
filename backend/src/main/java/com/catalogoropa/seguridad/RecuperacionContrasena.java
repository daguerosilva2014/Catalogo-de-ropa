package com.catalogoropa.seguridad;

import static com.catalogoropa.seguridad.DatosDeRegistro.correoEnmascarado;
import static com.catalogoropa.seguridad.DatosDeRegistro.sinCaracteresDeControl;

import com.catalogoropa.comun.DemasiadosIntentosException;
import com.catalogoropa.comun.LimitadorDeIntentos;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pedido de un enlace de recuperación y confirmación de la contraseña nueva.
 */
@Service
public class RecuperacionContrasena {

    private static final Logger log = LoggerFactory.getLogger(RecuperacionContrasena.class);

    static final int MAXIMO_PEDIDOS_POR_CORREO = 3;
    static final int MAXIMO_PEDIDOS_POR_IP = 10;
    static final Duration VENTANA = Duration.ofHours(1);

    private final EnvioEnlaceRecuperacion envio;
    private final TokenRecuperacionRepository tokens;
    private final PasswordEncoder passwordEncoder;
    // Se reutiliza el limitador del login, pero acá se registra cada pedido y no solo los fallidos:
    // el límite es sobre la cantidad de correos que se pueden pedir.
    private final LimitadorDeIntentos pedidosPorCorreo;
    private final LimitadorDeIntentos pedidosPorIp;

    public RecuperacionContrasena(EnvioEnlaceRecuperacion envio, TokenRecuperacionRepository tokens,
            PasswordEncoder passwordEncoder) {
        this.envio = envio;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.pedidosPorCorreo = new LimitadorDeIntentos(MAXIMO_PEDIDOS_POR_CORREO, VENTANA, Clock.systemUTC());
        this.pedidosPorIp = new LimitadorDeIntentos(MAXIMO_PEDIDOS_POR_IP, VENTANA, Clock.systemUTC());
    }

    /**
     * Acepta el pedido y delega el envío, que continúa en segundo plano. Exista o no la cuenta,
     * el resultado visible es el mismo.
     */
    public void solicitar(String correo, String ip) {
        String correoNormalizado = Administrador.normalizarCorreo(correo);
        String ipRegistrada = sinCaracteresDeControl(ip);

        Duration espera = mayor(pedidosPorCorreo.tiempoDeEspera(correoNormalizado), pedidosPorIp.tiempoDeEspera(ip));
        if (!espera.isZero()) {
            log.warn("Pedido de recuperación rechazado por límite: correo={} ip={}",
                    correoEnmascarado(correoNormalizado), ipRegistrada);
            throw new DemasiadosIntentosException(espera);
        }
        pedidosPorCorreo.registrarFallo(correoNormalizado);
        pedidosPorIp.registrarFallo(ip);

        log.info("Pedido de recuperación: correo={} ip={}", correoEnmascarado(correoNormalizado), ipRegistrada);
        envio.enviarSiExisteLaCuenta(correoNormalizado);
    }

    /**
     * Cambia la contraseña si el enlace es válido. Marcar el token como usado y cambiar la contraseña
     * ocurren en la misma transacción: o se hacen las dos cosas, o ninguna.
     */
    @Transactional
    public void confirmar(String token, String nuevaContrasena, String ip) {
        Instant ahora = Instant.now();
        TokenRecuperacion recuperacion = tokens.findByHashToken(TokenRecuperacion.hashDe(token))
                .filter(t -> t.estaVigente(ahora))
                .orElseThrow(() -> {
                    log.warn("Enlace de recuperación inválido, vencido o usado: ip={}", sinCaracteresDeControl(ip));
                    return new EnlaceRecuperacionInvalidoException();
                });

        // Si la contraseña no cumple la política, el enlace sigue sirviendo para intentar otra.
        List<String> incumplimientos = PoliticaContrasena.incumplimientos(nuevaContrasena);
        if (!incumplimientos.isEmpty()) {
            throw new ContrasenaInvalidaException(incumplimientos);
        }

        Administrador administrador = recuperacion.getAdministrador();
        recuperacion.marcarUsado(ahora);
        administrador.cambiarContrasena(passwordEncoder.encode(nuevaContrasena));
        log.info("Contraseña cambiada mediante recuperación: correo={} ip={}",
                correoEnmascarado(administrador.getCorreo()), sinCaracteresDeControl(ip));
    }

    /** Solo para pruebas: el estado en memoria se comparte entre los tests de un mismo contexto de Spring. */
    void reiniciarLimites() {
        pedidosPorCorreo.vaciar();
        pedidosPorIp.vaciar();
    }

    private static Duration mayor(Duration a, Duration b) {
        return a.compareTo(b) >= 0 ? a : b;
    }
}
