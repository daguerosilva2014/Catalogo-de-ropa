package com.catalogoropa;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba solo el controlador; que la ruta sea pública se prueba en AccesoIntegracionTest.
@WebMvcTest(EstadoController.class)
@AutoConfigureMockMvc(addFilters = false)
class EstadoControllerTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void informaQueElServidorEstaDisponible() throws Exception {
        mvc.perform(get("/api/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("disponible"));
    }
}
