package com.catalogoropa.mensajes;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Como en CategoriaIntegracionTest, el administrador se simula con user() y csrf(). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class MensajeIntegracionTest {

    private static final String RUTA = "/api/admin/mensajes/consulta-compra";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PlantillaMensajeRepository plantillas;

    @AfterEach
    void limpiar() {
        plantillas.deleteAll();
    }

    @Test
    void sinSesionNoSePuedeConsultarNiModificar() throws Exception {
        mvc.perform(get(RUTA)).andExpect(status().isUnauthorized());
        mvc.perform(put(RUTA).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json("{productos} {total}")))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(RUTA).with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenCsrfNoSePuedeModificar() throws Exception {
        mvc.perform(put(RUTA).with(user("admin@example.com"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("{productos} {total}")))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinCambiosDevuelveElTextoOriginalConSusMarcadoresYLaVistaPrevia() throws Exception {
        mvc.perform(comoAdmin(get(RUTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value(TipoMensaje.CONSULTA_COMPRA.textoOriginal()))
                .andExpect(jsonPath("$.modificado").value(false))
                .andExpect(jsonPath("$.marcadores[2].nombre").value("productos"))
                .andExpect(jsonPath("$.marcadores[2].obligatorio").value(true))
                .andExpect(jsonPath("$.ejemplo").value(containsString("Hola, soy Ana Pérez (+5491123456789).")))
                .andExpect(jsonPath("$.ejemplo").value(containsString("Total estimado: $ 75.999,90")));
    }

    @Test
    void guardaElTextoSinEspaciosSobrantesYLoDevuelveEnLasConsultasSiguientes() throws Exception {
        guardar("  ¡Hola! Soy {nombre}.\n{productos}\nTotal: {total}  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value("¡Hola! Soy {nombre}.\n{productos}\nTotal: {total}"))
                .andExpect(jsonPath("$.modificado").value(true))
                .andExpect(jsonPath("$.ejemplo").value(containsString("¡Hola! Soy Ana Pérez.")));

        // Guardar dos veces actualiza la misma plantilla.
        guardar("{productos} - {total}").andExpect(status().isOk());

        mvc.perform(comoAdmin(get(RUTA)))
                .andExpect(jsonPath("$.texto").value("{productos} - {total}"))
                .andExpect(jsonPath("$.modificado").value(true));
    }

    @Test
    void rechazaTextosSinLosMarcadoresObligatoriosOConMarcadoresDesconocidos() throws Exception {
        guardar("Hola, quiero {productos}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").value("Falta el marcador {total}."));
        guardar("Hola")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").value("Faltan los marcadores {productos} y {total}."));
        guardar("{productos} {total} {teléfono}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").value("{teléfono} no es un marcador válido. "
                        + "Podés usar {nombre}, {telefono}, {productos} y {total}."));
        guardar("   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").exists());
        guardar("{productos} {total}" + "a".repeat(1000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.texto").exists());

        // Ningún intento rechazado cambió el texto vigente.
        mvc.perform(comoAdmin(get(RUTA))).andExpect(jsonPath("$.modificado").value(false));
    }

    @Test
    void restaurarVuelveAlTextoOriginal() throws Exception {
        guardar("{productos} - {total}").andExpect(status().isOk());

        mvc.perform(comoAdmin(delete(RUTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texto").value(TipoMensaje.CONSULTA_COMPRA.textoOriginal()))
                .andExpect(jsonPath("$.modificado").value(false));

        // Restaurar un texto que no se modificó no es un error.
        mvc.perform(comoAdmin(delete(RUTA))).andExpect(status().isOk());
    }

    private ResultActions guardar(String texto) throws Exception {
        return mvc.perform(comoAdmin(put(RUTA)).contentType(MediaType.APPLICATION_JSON).content(json(texto)));
    }

    private static MockHttpServletRequestBuilder comoAdmin(MockHttpServletRequestBuilder pedido) {
        return pedido.with(user("admin@example.com")).with(csrf());
    }

    private static String json(String texto) {
        return "{\"texto\": \"" + texto.replace("\n", "\\n") + "\"}";
    }
}
