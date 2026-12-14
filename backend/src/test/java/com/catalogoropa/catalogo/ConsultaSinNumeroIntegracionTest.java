package com.catalogoropa.catalogo;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Sin app.whatsapp.numero (la configuración por defecto) el backend arranca y la consulta responde 503. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ConsultaSinNumeroIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void laConsultaNoEstaDisponibleYElCatalogoSigueFuncionando() throws Exception {
        // El CSRF real se prueba en ConsultaIntegracionTest; acá alcanza con el token de Spring Security Test.
        mvc.perform(post("/api/catalogo/consultas").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre": "Ana", "telefono": "1123456789",
                                 "items": [{"varianteId": 1, "cantidad": 1, "precioMostrado": 100}]}"""))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail")
                        .value("Las consultas por WhatsApp no están disponibles en este momento. Probá más tarde."));
        mvc.perform(get("/api/catalogo/productos")).andExpect(status().isOk());
    }
}
