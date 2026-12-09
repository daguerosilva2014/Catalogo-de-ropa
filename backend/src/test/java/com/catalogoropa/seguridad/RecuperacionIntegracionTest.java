package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import jakarta.servlet.http.Cookie;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.SyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, RecuperacionIntegracionTest.EnvioSincronico.class})
class RecuperacionIntegracionTest {

    private static final String CORREO = "admin@ejemplo.com";
    private static final String CONTRASENA = "Clave123!";
    private static final String NUEVA_CONTRASENA = "Nueva456#";
    private static final Pattern TOKEN_EN_ENLACE =
            Pattern.compile("http://localhost:5173/admin/recuperar/nueva#token=([A-Za-z0-9_-]{43})");

    /**
     * En las pruebas, los métodos @Async se ejecutan en el mismo hilo: así, cuando termina la solicitud,
     * el correo ya se "envió" y se puede verificar sin esperas. Lo asíncrono es la configuración de Spring
     * (@EnableAsync), no la lógica que se prueba acá.
     */
    @TestConfiguration
    static class EnvioSincronico {
        @Bean
        TaskExecutor taskExecutor() {
            return new SyncTaskExecutor();
        }
    }

    // Reemplaza al servidor de correo: permite ver el mensaje enviado o simular una falla.
    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AltaAdministrador alta;

    @Autowired
    private AdministradorRepository administradores;

    @Autowired
    private InicioDeSesion inicioDeSesion;

    @Autowired
    private RecuperacionContrasena recuperacion;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void crearAdministrador() {
        alta.crear(CORREO, CONTRASENA);
    }

    @AfterEach
    void limpiarEstado() {
        // La clave foránea borra en cascada los tokens del administrador.
        administradores.deleteAll();
        inicioDeSesion.reiniciarLimites();
        recuperacion.reiniciarLimites();
    }

    @Test
    void correoExistenteEInexistenteRecibenLaMismaRespuestaPeroSoloSeEnviaUnCorreo() throws Exception {
        for (String correo : new String[] {CORREO, "nadie@ejemplo.com"}) {
            solicitar(correo, "10.0.0.1")
                    .andExpect(status().isAccepted())
                    .andExpect(jsonPath("$.mensaje").value(RecuperacionController.MENSAJE_PEDIDO_RECIBIDO));
        }

        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(enviado.capture());
        assertThat(enviado.getValue().getTo()).containsExactly(CORREO);
    }

    @Test
    void conElEnlaceSeEstableceUnaContrasenaNuevaYLaAnteriorDejaDeFuncionar() throws Exception {
        String token = pedirEnlace();

        confirmar(token, NUEVA_CONTRASENA).andExpect(status().isNoContent());

        login(CORREO, CONTRASENA).andExpect(status().isUnauthorized());
        login(CORREO, NUEVA_CONTRASENA).andExpect(status().isNoContent());
    }

    @Test
    void elEnlaceSePuedeUsarUnaSolaVez() throws Exception {
        String token = pedirEnlace();
        confirmar(token, NUEVA_CONTRASENA).andExpect(status().isNoContent());

        confirmar(token, "Otra789$")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El enlace no es válido, venció o ya se usó. Pedí uno nuevo."));
        login(CORREO, NUEVA_CONTRASENA).andExpect(status().isNoContent());
    }

    @Test
    void unEnlaceVencidoSeRechazaYLaContrasenaNoCambia() throws Exception {
        String token = pedirEnlace();
        jdbc.update("UPDATE token_recuperacion SET vence_en = now() - interval '1 second'");

        confirmar(token, NUEVA_CONTRASENA).andExpect(status().isBadRequest());
        login(CORREO, CONTRASENA).andExpect(status().isNoContent());
    }

    @Test
    void unTokenInventadoSeRechazaConElMismoMensaje() throws Exception {
        confirmar(TokenRecuperacion.generarValor(), NUEVA_CONTRASENA)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("El enlace no es válido, venció o ya se usó. Pedí uno nuevo."));
    }

    @Test
    void pedirUnEnlaceNuevoInvalidaElAnterior() throws Exception {
        String anterior = pedirEnlace();
        String nuevo = pedirEnlace();

        confirmar(anterior, NUEVA_CONTRASENA).andExpect(status().isBadRequest());
        confirmar(nuevo, NUEVA_CONTRASENA).andExpect(status().isNoContent());
    }

    @Test
    void unaContrasenaQueNoCumpleLaPoliticaDevuelve422YElEnlaceSigueSirviendo() throws Exception {
        String token = pedirEnlace();

        confirmar(token, "corta")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errores").isArray())
                .andExpect(jsonPath("$.errores[0]").value("Debe tener al menos 8 caracteres."));
        confirmar(token, NUEVA_CONTRASENA).andExpect(status().isNoContent());
    }

    @Test
    void alRecuperarLaContrasenaSeInvalidanLasSesionesAbiertas() throws Exception {
        MockHttpSession sesion = iniciarSesion();
        mvc.perform(get("/api/acceso/sesion").session(sesion)).andExpect(status().isOk());

        confirmar(pedirEnlace(), NUEVA_CONTRASENA).andExpect(status().isNoContent());

        mvc.perform(get("/api/acceso/sesion").session(sesion)).andExpect(status().isUnauthorized());
        assertThat(sesion.isInvalid()).isTrue();
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void siFallaElEnvioSeRespondeIgualSeConservaLaContrasenaYQuedaRegistrado(CapturedOutput salida) throws Exception {
        doThrow(new MailSendException("servidor caído")).when(mailSender).send(any(SimpleMailMessage.class));

        solicitar(CORREO, "10.0.0.1")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.mensaje").value(RecuperacionController.MENSAJE_PEDIDO_RECIBIDO));

        login(CORREO, CONTRASENA).andExpect(status().isNoContent());
        assertThat(salida.getOut())
                .contains("Falla al enviar el enlace de recuperación: correo=a***@ejemplo.com error=MailSendException");
    }

    @Test
    void despuesDe3PedidosConUnCorreoSeRechazanLosSiguientes() throws Exception {
        for (int i = 0; i < RecuperacionContrasena.MAXIMO_PEDIDOS_POR_CORREO; i++) {
            solicitar(CORREO, "10.0.0." + i).andExpect(status().isAccepted());
        }

        solicitar(CORREO, "10.0.0.99")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value("Se superó la cantidad de intentos. Volvé a intentar en 60 minutos."));
        verify(mailSender, times(RecuperacionContrasena.MAXIMO_PEDIDOS_POR_CORREO)).send(any(SimpleMailMessage.class));
    }

    @Test
    void despuesDe10PedidosDesdeUnaIpSeBloqueaEsaIpPeroNoOtras() throws Exception {
        for (int i = 0; i < RecuperacionContrasena.MAXIMO_PEDIDOS_POR_IP; i++) {
            solicitar("persona" + i + "@ejemplo.com", "10.0.0.66").andExpect(status().isAccepted());
        }

        solicitar(CORREO, "10.0.0.66").andExpect(status().isTooManyRequests());
        solicitar(CORREO, "10.0.0.7").andExpect(status().isAccepted());
    }

    @Test
    void sinTokenCsrfElPedidoEsRechazado() throws Exception {
        mvc.perform(post("/api/acceso/recuperacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\": \"%s\"}".formatted(CORREO)))
                .andExpect(status().isForbidden());
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void losLogsRegistranLaRecuperacionSinElTokenNiLaContrasena(CapturedOutput salida) throws Exception {
        String token = pedirEnlace();
        confirmar(token, NUEVA_CONTRASENA).andExpect(status().isNoContent());

        assertThat(salida.getOut())
                .contains("Pedido de recuperación: correo=a***@ejemplo.com ip=10.0.0.1")
                .contains("Enlace de recuperación enviado: correo=a***@ejemplo.com")
                .contains("Contraseña cambiada mediante recuperación: correo=a***@ejemplo.com ip=127.0.0.1")
                .doesNotContain(token)
                .doesNotContain(NUEVA_CONTRASENA)
                .doesNotContain(CORREO);
    }

    /** Pide un enlace y devuelve el token que llegó en el correo. */
    private String pedirEnlace() throws Exception {
        solicitar(CORREO, "10.0.0.1").andExpect(status().isAccepted());

        ArgumentCaptor<SimpleMailMessage> enviado = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(enviado.capture());
        Matcher enlace = TOKEN_EN_ENLACE.matcher(enviado.getValue().getText());
        assertThat(enlace.find()).as("enlace en el correo").isTrue();
        return enlace.group(1);
    }

    private ResultActions solicitar(String correo, String ip) throws Exception {
        return mvc.perform(post("/api/acceso/recuperacion").with(tokenCsrf())
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\": \"%s\"}".formatted(correo)));
    }

    private ResultActions confirmar(String token, String nuevaContrasena) throws Exception {
        return mvc.perform(post("/api/acceso/recuperacion/confirmar").with(tokenCsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\": \"%s\", \"nuevaContrasena\": \"%s\"}".formatted(token, nuevaContrasena)));
    }

    private ResultActions login(String correo, String contrasena) throws Exception {
        return mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"correo\": \"%s\", \"contrasena\": \"%s\"}".formatted(correo, contrasena)));
    }

    private MockHttpSession iniciarSesion() throws Exception {
        MvcResult resultado = login(CORREO, CONTRASENA).andExpect(status().isNoContent()).andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    /** Igual que en AccesoIntegracionTest: obtiene el token CSRF real consultando la sesión. */
    private RequestPostProcessor tokenCsrf() throws Exception {
        Cookie token = mvc.perform(get("/api/acceso/sesion")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).as("cookie XSRF-TOKEN").isNotNull();
        return request -> {
            request.setCookies(token);
            request.addHeader("X-XSRF-TOKEN", token.getValue());
            return request;
        };
    }
}
