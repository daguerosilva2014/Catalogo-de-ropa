package com.catalogoropa.seguridad;

import static com.catalogoropa.seguridad.DatosDeRegistro.correoEnmascarado;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Genera el enlace de recuperación y lo envía por correo, en segundo plano.
 *
 * <p>Se ejecuta de forma asíncrona para que la respuesta al pedido tarde lo mismo exista o no la cuenta:
 * si solo se enviara el correo cuando existe, el tiempo de respuesta revelaría qué correos están registrados.
 */
@Service
public class EnvioEnlaceRecuperacion {

    private static final Logger log = LoggerFactory.getLogger(EnvioEnlaceRecuperacion.class);

    private final AdministradorRepository administradores;
    private final TokenRecuperacionRepository tokens;
    private final JavaMailSender mailSender;
    private final String remitente;
    private final String urlPublica;

    public EnvioEnlaceRecuperacion(AdministradorRepository administradores, TokenRecuperacionRepository tokens,
            JavaMailSender mailSender, @Value("${app.correo.remitente}") String remitente,
            @Value("${app.url-publica}") String urlPublica) {
        this.administradores = administradores;
        this.tokens = tokens;
        this.mailSender = mailSender;
        this.remitente = remitente;
        this.urlPublica = urlPublica;
    }

    /** Recibe el correo ya normalizado. Si no corresponde a una cuenta, no hace nada más que registrarlo. */
    @Async
    public void enviarSiExisteLaCuenta(String correo) {
        administradores.findByCorreo(correo).ifPresentOrElse(
                this::enviar,
                () -> log.info("Pedido de recuperación para un correo sin cuenta: correo={}", correoEnmascarado(correo)));
    }

    private void enviar(Administrador administrador) {
        // Un pedido nuevo invalida los enlaces anteriores, aunque después falle el envío: el enlace nuevo
        // queda guardado sin que nadie lo conozca, y el administrador puede volver a pedir otro.
        tokens.eliminarNoUsados(administrador);
        String token = TokenRecuperacion.generarValor();
        tokens.save(new TokenRecuperacion(administrador, TokenRecuperacion.hashDe(token), Instant.now()));

        try {
            mailSender.send(mensaje(administrador.getCorreo(), token));
            log.info("Enlace de recuperación enviado: correo={}", correoEnmascarado(administrador.getCorreo()));
        } catch (MailException e) {
            // Solo el tipo de error: el mensaje de la excepción podría incluir el contenido del correo.
            log.error("Falla al enviar el enlace de recuperación: correo={} error={}",
                    correoEnmascarado(administrador.getCorreo()), e.getClass().getSimpleName());
        }
    }

    private SimpleMailMessage mensaje(String destinatario, String token) {
        // El token va en el fragmento (#): el navegador no lo envía al servidor, así que no queda en los
        // registros de acceso ni en el header Referer.
        String enlace = urlPublica + "/admin/recuperar/nueva#token=" + token;
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject("Recuperación de contraseña");
        mensaje.setText("""
                Recibimos un pedido para cambiar la contraseña del panel de administración.

                Para elegir una contraseña nueva, abrí este enlace:
                %s

                El enlace vence en %d minutos y se puede usar una sola vez.
                Si no lo pediste, ignorá este correo: tu contraseña actual sigue funcionando.
                """.formatted(enlace, TokenRecuperacion.VIGENCIA.toMinutes()));
        return mensaje;
    }
}
