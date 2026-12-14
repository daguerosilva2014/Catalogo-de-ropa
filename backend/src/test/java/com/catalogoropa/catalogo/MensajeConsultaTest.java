package com.catalogoropa.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import com.catalogoropa.comun.Telefono;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MensajeConsultaTest {

    @Test
    void incluyeLosDatosDelClienteCadaPrendaYElTotal() {
        String mensaje = MensajeConsulta.armar("Ana", new Telefono("+5491123456789"), List.of(
                new MensajeConsulta.Linea("Remera básica", Talle.M, "Negro", 2, new BigDecimal("20000")),
                new MensajeConsulta.Linea("Buzo", Talle.XL, "Gris", 1, new BigDecimal("35999.90"))));

        assertThat(mensaje).isEqualTo("""
                Hola, soy Ana (+5491123456789). Quiero consultar por:
                - Remera básica, talle M, color Negro: 2 × $ 20.000,00 = $ 40.000,00
                - Buzo, talle XL, color Gris: 1 × $ 35.999,90 = $ 35.999,90
                Total estimado: $ 75.999,90
                Entiendo que la disponibilidad se tiene que confirmar.""");
    }

    @Test
    void formateaPreciosSinDependerDelIdiomaDelServidor() {
        assertThat(MensajeConsulta.precio(new BigDecimal("1234567.5"))).isEqualTo("$ 1.234.567,50");
        assertThat(MensajeConsulta.precio(new BigDecimal("0"))).isEqualTo("$ 0,00");
    }
}
