package com.catalogoropa.seguridad;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, AccesoIntegracionTest.RutaPrivadaDePrueba.class})
class AccesoIntegracionTest {

    private static final String CORREO = "admin@ejemplo.com";
    private static final String CONTRASENA = "Clave123!";
    private static final String RUTA_PRIVADA = "/api/admin/prueba";

    /** Ruta privada que solo existe en las pruebas, mientras el panel no tenga operaciones reales. */
    @RestController
    static class RutaPrivadaDePrueba {
        @GetMapping(RUTA_PRIVADA)
        Map<String, String> prueba() {
            return Map.of("acceso", "concedido");
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AltaAdministrador alta;

    @Autowired
    private AdministradorRepository administradores;

    @BeforeEach
    void crearAdministrador() {
        alta.crear(CORREO, CONTRASENA);
    }

    @Autowired
    private InicioDeSesion inicioDeSesion;

    @AfterEach
    void limpiarEstado() {
        administradores.deleteAll();
        inicioDeSesion.reiniciarLimites();
    }

    @Test
    void lasRutasPublicasNoRequierenSesion() throws Exception {
        mvc.perform(get("/api/estado")).andExpect(status().isOk());
    }

    @Test
    void unaRutaPrivadaSinSesionDevuelve401() throws Exception {
        mvc.perform(get(RUTA_PRIVADA)).andExpect(status().isUnauthorized());
    }

    @Test
    void conCredencialesValidasObtieneUnaSesionQuePermiteLasOperacionesPrivadas() throws Exception {
        MockHttpSession sesion = iniciarSesion(CORREO, CONTRASENA);

        mvc.perform(get(RUTA_PRIVADA).session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceso").value("concedido"));
        mvc.perform(get("/api/acceso/sesion").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(CORREO));
    }

    @Test
    void elCorreoNoDistingueMayusculas() throws Exception {
        iniciarSesion("ADMIN@Ejemplo.com", CONTRASENA);
    }

    @Test
    void contrasenaIncorrectaYCorreoInexistenteDanLaMismaRespuesta() throws Exception {
        for (String[] credenciales : new String[][] {{CORREO, "Incorrecta1!"}, {"nadie@ejemplo.com", CONTRASENA}}) {
            mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(credenciales[0], credenciales[1])))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("Correo o contraseña incorrectos."))
                    .andExpect(cookie().doesNotExist("JSESSIONID"));
        }
    }

    @Test
    void unaContrasenaDeMasDe72BytesSeRechazaComoCredencialInvalida() throws Exception {
        mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(CORREO, "Aa1!" + "x".repeat(100))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void datosVaciosDevuelven400() throws Exception {
        mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sinTokenCsrfElLoginEsRechazado() throws Exception {
        mvc.perform(post("/api/acceso/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(CORREO, CONTRASENA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void flujoDelNavegadorConsultaLaSesionObtieneElTokenYLoReenviaEnElHeader() throws Exception {
        MvcResult consulta = mvc.perform(get("/api/acceso/sesion"))
                .andExpect(status().isUnauthorized())
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andReturn();
        Cookie token = consulta.getResponse().getCookie("XSRF-TOKEN");

        mvc.perform(post("/api/acceso/login")
                        .cookie(token)
                        .header("X-XSRF-TOKEN", token.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(CORREO, CONTRASENA)))
                .andExpect(status().isNoContent());
    }

    @Test
    void alIniciarSesionCambiaElIdentificadorDeLaSesion() throws Exception {
        MockHttpSession sesionPrevia = new MockHttpSession();
        String idPrevio = sesionPrevia.getId();

        MvcResult resultado = mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                        .session(sesionPrevia)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(CORREO, CONTRASENA)))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(resultado.getRequest().getSession().getId()).isNotEqualTo(idPrevio);
    }

    @Test
    void alCerrarSesionLaSesionDejaDePermitirOperacionesPrivadas() throws Exception {
        MockHttpSession sesion = iniciarSesion(CORREO, CONTRASENA);

        mvc.perform(post("/api/acceso/logout").with(tokenCsrf()).session(sesion))
                .andExpect(status().isNoContent());

        assertThat(sesion.isInvalid()).isTrue();
        mvc.perform(get(RUTA_PRIVADA).session(sesion)).andExpect(status().isUnauthorized());
    }

    @Test
    void despuesDe5FallosConUnCorreoSeRechazaInclusoLaContrasenaCorrecta() throws Exception {
        for (int i = 0; i < InicioDeSesion.MAXIMO_FALLOS_POR_CORREO; i++) {
            intentarLogin(CORREO, "Incorrecta1!", "10.0.0.1").andExpect(status().isUnauthorized());
        }

        intentarLogin(CORREO, CONTRASENA, "10.0.0.2")
                .andExpect(status().isTooManyRequests())
                // Unos 900 segundos (15 min), menos lo que tardaron los intentos anteriores.
                .andExpect(header().string("Retry-After", matchesPattern("\\d+")))
                .andExpect(jsonPath("$.title").value("Demasiados intentos"))
                .andExpect(jsonPath("$.detail").value("Se superó la cantidad de intentos. Volvé a intentar en 15 minutos."))
                .andExpect(cookie().doesNotExist("JSESSIONID"));
    }

    @Test
    void despuesDe20FallosDesdeUnaIpSeBloqueaEsaIpPeroNoOtras() throws Exception {
        for (int i = 0; i < InicioDeSesion.MAXIMO_FALLOS_POR_IP; i++) {
            intentarLogin("intruso" + i + "@ejemplo.com", "Incorrecta1!", "10.0.0.66")
                    .andExpect(status().isUnauthorized());
        }

        intentarLogin(CORREO, CONTRASENA, "10.0.0.66").andExpect(status().isTooManyRequests());
        intentarLogin(CORREO, CONTRASENA, "10.0.0.7").andExpect(status().isNoContent());
    }

    @Test
    void unLoginExitosoBorraLosFallosDelCorreo() throws Exception {
        for (int i = 0; i < 4; i++) {
            intentarLogin(CORREO, "Incorrecta1!", "10.0.0.1").andExpect(status().isUnauthorized());
        }
        intentarLogin(CORREO, CONTRASENA, "10.0.0.1").andExpect(status().isNoContent());

        for (int i = 0; i < 4; i++) {
            intentarLogin(CORREO, "Incorrecta1!", "10.0.0.1").andExpect(status().isUnauthorized());
        }
        intentarLogin(CORREO, CONTRASENA, "10.0.0.1").andExpect(status().isNoContent());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void losLogsRegistranLosIntentosConElCorreoEnmascaradoYSinLaContrasena(CapturedOutput salida) throws Exception {
        intentarLogin(CORREO, "Incorrecta1!", "10.0.0.1").andExpect(status().isUnauthorized());
        intentarLogin(CORREO, CONTRASENA, "10.0.0.1").andExpect(status().isNoContent());

        assertThat(salida.getOut())
                .contains("Inicio de sesión fallido: correo=a***@ejemplo.com ip=10.0.0.1")
                .contains("Inicio de sesión exitoso: correo=a***@ejemplo.com ip=10.0.0.1")
                .doesNotContain("Incorrecta1!")
                .doesNotContain(CONTRASENA)
                .doesNotContain(CORREO);
    }

    private ResultActions intentarLogin(String correo, String contrasena,
            String ip) throws Exception {
        return mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(correo, contrasena)));
    }

    private MockHttpSession iniciarSesion(String correo, String contrasena) throws Exception {
        MvcResult resultado = mvc.perform(post("/api/acceso/login").with(tokenCsrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(correo, contrasena)))
                .andExpect(status().isNoContent())
                .andReturn();
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }

    /**
     * Obtiene un token CSRF real, como lo hace React: consulta la sesión, lee la cookie XSRF-TOKEN
     * y la reenvía junto con el header X-XSRF-TOKEN. Así las pruebas ejercitan la configuración verdadera.
     */
    private RequestPostProcessor tokenCsrf() throws Exception {
        Cookie token = mvc.perform(get("/api/acceso/sesion")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).as("cookie XSRF-TOKEN").isNotNull();
        return request -> {
            request.setCookies(token);
            request.addHeader("X-XSRF-TOKEN", token.getValue());
            return request;
        };
    }

    private static String json(String correo, String contrasena) {
        return """
                {"correo": "%s", "contrasena": "%s"}""".formatted(correo, contrasena);
    }
}
