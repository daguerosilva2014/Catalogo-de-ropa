package com.catalogoropa.mensajes;

import com.catalogoropa.mensajes.PlantillasDeMensaje.Plantilla;
import com.catalogoropa.mensajes.TipoMensaje.Marcador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Edición del mensaje de consulta de compra. Al estar bajo /api/admin, requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin/mensajes/consulta-compra")
public class MensajeController {

    private static final TipoMensaje TIPO = TipoMensaje.CONSULTA_COMPRA;

    private final PlantillasDeMensaje plantillas;

    public MensajeController(PlantillasDeMensaje plantillas) {
        this.plantillas = plantillas;
    }

    public record DatosPlantilla(@NotBlank @Size(max = 1000) String texto) {
    }

    public record PlantillaRespuesta(String texto, boolean modificado, List<Marcador> marcadores, String ejemplo) {
    }

    @GetMapping
    public PlantillaRespuesta obtener() {
        return respuesta(plantillas.obtener(TIPO));
    }

    @PutMapping
    public PlantillaRespuesta guardar(@Valid @RequestBody DatosPlantilla datos) {
        return respuesta(plantillas.guardar(TIPO, datos.texto()));
    }

    @DeleteMapping
    public PlantillaRespuesta restaurar() {
        return respuesta(plantillas.restaurar(TIPO));
    }

    private PlantillaRespuesta respuesta(Plantilla plantilla) {
        return new PlantillaRespuesta(plantilla.texto(), plantilla.modificado(), TIPO.marcadores(),
                plantillas.ejemplo(plantilla.texto(), TIPO));
    }

    /** Se informa como un error del campo, igual que las validaciones de @Valid, para mostrarlo junto al texto. */
    @ExceptionHandler(PlantillaInvalidaException.class)
    ProblemDetail invalida(PlantillaInvalidaException e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revisá los datos ingresados.");
        problema.setTitle("Datos inválidos");
        problema.setProperty("campos", Map.of("texto", e.getMessage()));
        return problema;
    }
}
