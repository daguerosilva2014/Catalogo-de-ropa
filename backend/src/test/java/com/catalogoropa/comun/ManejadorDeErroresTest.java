package com.catalogoropa.comun;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.catalogoropa.TestcontainersConfiguration;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser
@Import({TestcontainersConfiguration.class, ManejadorDeErroresTest.RutaDePrueba.class})
class ManejadorDeErroresTest {

    private static final String RUTA = "/api/admin/prueba-validacion";
    private static final String RUTA_ARCHIVO = "/api/admin/prueba-archivo";

    record Datos(@NotBlank @Size(max = 5) String nombre, @Positive Integer cantidad) {
    }

    /** Ruta que solo existe en las pruebas, para ejercitar las validaciones sin depender de otra funcionalidad. */
    @RestController
    static class RutaDePrueba {
        @PostMapping(RUTA)
        Datos recibir(@Valid @RequestBody Datos datos) {
            return datos;
        }

        // MockMvc no aplica el límite de multipart, así que se simula el rechazo de Spring.
        @PostMapping(RUTA_ARCHIVO)
        void recibirArchivo() {
            throw new MaxUploadSizeExceededException(5 * 1024 * 1024);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void informaCadaCampoInvalidoConUnMensajeEnEspanol() throws Exception {
        enviar("{\"nombre\": \"\", \"cantidad\": 0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Datos inválidos"))
                .andExpect(jsonPath("$.detail").value("Revisá los datos ingresados."))
                .andExpect(jsonPath("$.campos.nombre").value("Completá este dato."))
                .andExpect(jsonPath("$.campos.cantidad").value("Debe ser mayor que cero."));
    }

    @Test
    void elMensajeDeLongitudIncluyeElMaximo() throws Exception {
        enviar("{\"nombre\": \"demasiado largo\", \"cantidad\": 1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").value("Debe tener como máximo 5 caracteres."));
    }

    @Test
    void unJsonMalFormadoOConTiposIncorrectosSeRechazaConUnMensajeClaro() throws Exception {
        for (String cuerpo : new String[] {"{\"nombre\": ", "{\"nombre\": \"a\", \"cantidad\": \"muchos\"}"}) {
            enviar(cuerpo)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("La solicitud no tiene un formato válido."));
        }
    }

    @Test
    void datosValidosPasanSinErrores() throws Exception {
        enviar("{\"nombre\": \"ok\", \"cantidad\": 2}").andExpect(status().isOk());
    }

    @Test
    void unArchivoDemasiadoGrandeSeRechazaCon413YElLimiteConfigurado() throws Exception {
        mvc.perform(post(RUTA_ARCHIVO).with(csrf()))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.detail").value("El archivo pesa más de 5 MB."));
    }

    private ResultActions enviar(String cuerpo) throws Exception {
        return mvc.perform(post(RUTA).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }
}
