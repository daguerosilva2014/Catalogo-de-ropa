package com.catalogoropa.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Variantes de una prenda y sus colores. Requiere la sesión del administrador. */
@RestController
@RequestMapping("/api/admin")
public class VarianteController {

    private final Variantes variantes;

    public VarianteController(Variantes variantes) {
        this.variantes = variantes;
    }

    public record SolicitudVariante(
            @NotNull Talle talle,
            @NotBlank @Size(max = 30) String color,
            @NotNull @PositiveOrZero @Max(100_000) Integer stockInicial) {
    }

    public record SolicitudRenombrarColor(@NotBlank @Size(max = 30) String actual,
            @NotBlank @Size(max = 30) String nuevo) {
    }

    public record VarianteRespuesta(Long id, Talle talle, String color, int stock) {
        static VarianteRespuesta de(Variante variante) {
            return new VarianteRespuesta(variante.getId(), variante.getTalle(), variante.getColor(),
                    variante.getStock());
        }
    }

    @PostMapping("/productos/{productoId}/variantes")
    @ResponseStatus(HttpStatus.CREATED)
    public VarianteRespuesta crear(@PathVariable Long productoId, @Valid @RequestBody SolicitudVariante solicitud) {
        return VarianteRespuesta.de(variantes.crear(productoId, solicitud.talle(), solicitud.color(),
                solicitud.stockInicial()));
    }

    @DeleteMapping("/variantes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        variantes.eliminar(id);
    }

    @PostMapping("/productos/{productoId}/colores/renombrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renombrarColor(@PathVariable Long productoId,
            @Valid @RequestBody SolicitudRenombrarColor solicitud) {
        variantes.renombrarColor(productoId, solicitud.actual(), solicitud.nuevo());
    }
}
