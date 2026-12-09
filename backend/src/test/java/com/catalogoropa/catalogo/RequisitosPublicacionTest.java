package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RequisitosPublicacionTest {

    private final Categoria remeras = new Categoria("Remeras");
    private final Producto completa = new Producto("Remera", "Algodón", remeras, new BigDecimal("1000"));

    @Test
    void unaPrendaCompletaNoTieneFaltantes() {
        assertThat(RequisitosPublicacion.faltantes(completa, List.of(variante("Negro")), List.of(foto("Negro"))))
                .isEmpty();
    }

    @Test
    void informaCadaDatoGeneralQueFalta() {
        Producto vacia = new Producto("Remera", null, null, null);

        assertThat(RequisitosPublicacion.faltantes(vacia, List.of(), List.of())).containsExactly(
                "Falta la descripción.", "Falta la categoría.", "Falta el precio.", "Falta al menos una variante.");
    }

    @Test
    void cadaColorDeLasVariantesNecesitaAlMenosUnaFotoSinDistinguirMayusculas() {
        List<Variante> variantes = List.of(variante("Rojo"), variante("negro"), variante("Azul"), variante("Rojo"));
        List<Foto> fotos = List.of(foto("NEGRO"));

        assertThat(RequisitosPublicacion.faltantes(completa, variantes, fotos))
                .containsExactly("Falta una foto del color Azul.", "Falta una foto del color Rojo.");
    }

    @Test
    void lasFotosDeUnColorSinVariantesNoReemplazanALasQueFaltan() {
        assertThat(RequisitosPublicacion.faltantes(completa, List.of(variante("Negro")), List.of(foto("Blanco"))))
                .containsExactly("Falta una foto del color Negro.");
    }

    private Variante variante(String color) {
        return new Variante(completa, Talle.M, color);
    }

    private Foto foto(String color) {
        return new Foto(completa, color, color + ".jpg", "image/jpeg");
    }
}
