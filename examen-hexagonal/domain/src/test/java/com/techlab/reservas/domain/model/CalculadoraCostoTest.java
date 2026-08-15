package com.techlab.reservas.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cálculo del precio, aislado del resto del modelo.
 *
 * <p>El orden de las operaciones —base, recargo de sábado, descuento de laboratorio y redondeo
 * final— es el que fija el enunciado, y estas pruebas lo dejan clavado.</p>
 */
@DisplayName("CalculadoraCosto")
class CalculadoraCostoTest {

    private static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime SABADO_09_00 = LocalDateTime.of(2026, 9, 12, 9, 0);

    @ParameterizedTest(name = "{0} de {1} h a {2} -> {3}")
    @CsvSource({
            // código,        horas, tarifa,  costo esperado
            "PROY-01,          4,     50.00,  200.00",   // base
            "LAB-LAPTOP-01,    4,     50.00,  180.00",   // descuento del 10 %
            "PROY-01,          1,     33.33,   33.33",   // tarifa con decimales
            "LAB-PROYECTOR-9,  8,     10.00,   72.00"    // descuento sobre ocho horas
    })
    @DisplayName("Jueves: costo base y descuento de laboratorio")
    void calculaCostoEnDiaHabil(String codigo, int horas, BigDecimal tarifa, BigDecimal esperado) {
        BigDecimal costo = CalculadoraCosto.calcular(
                codigo, JUEVES_09_00, JUEVES_09_00.plusHours(horas), tarifa);

        assertThat(costo).isEqualByComparingTo(esperado);
    }

    @ParameterizedTest(name = "{0} de {1} h a {2} -> {3}")
    @CsvSource({
            // código,       horas, tarifa,  costo esperado
            "PROY-01,         2,     50.00,  120.00",   // solo recargo: 100 * 1.20
            "LAB-CAMARA-02,   2,     50.00,  108.00",   // recargo y luego descuento: 100 * 1.20 * 0.90
            "LAB-CAMARA-02,   4,     50.00,  216.00"
    })
    @DisplayName("Sábado: recargo del 20 % y, después, el descuento de laboratorio")
    void calculaCostoEnSabado(String codigo, int horas, BigDecimal tarifa, BigDecimal esperado) {
        BigDecimal costo = CalculadoraCosto.calcular(
                codigo, SABADO_09_00, SABADO_09_00.plusHours(horas), tarifa);

        assertThat(costo).isEqualByComparingTo(esperado);
    }

    @Test
    @DisplayName("Cuenta la duración en bloques de 30 minutos")
    void cobraLasMediasHoras() {
        BigDecimal costo = CalculadoraCosto.calcular(
                "PROY-01", JUEVES_09_00, JUEVES_09_00.plusMinutes(90), new BigDecimal("50.00"));

        assertThat(costo).isEqualByComparingTo("75.00");
    }

    @Test
    @DisplayName("Regla 10 - redondea a dos decimales con HALF_UP")
    void redondeaConHalfUp() {
        // 1,5 h x 33.33 = 49.995 -> 50.00
        BigDecimal costo = CalculadoraCosto.calcular(
                "PROY-01", JUEVES_09_00, JUEVES_09_00.plusMinutes(90), new BigDecimal("33.33"));

        assertThat(costo).isEqualTo(new BigDecimal("50.00"));
        assertThat(costo.scale()).isEqualTo(2);
    }

    @Test
    @DisplayName("Regla 10 - el descuento con decimales periódicos también queda con dos decimales")
    void redondeaElDescuento() {
        // 1 h x 33.33 = 33.33 -> descuento 10 % = 29.997 -> 30.00
        BigDecimal costo = CalculadoraCosto.calcular(
                "LAB-X", JUEVES_09_00, JUEVES_09_00.plusHours(1), new BigDecimal("33.33"));

        assertThat(costo).isEqualTo(new BigDecimal("30.00"));
    }

    @Test
    @DisplayName("Solo el prefijo exacto LAB- activa el descuento")
    void distingueElPrefijoDeLaboratorio() {
        assertThat(CalculadoraCosto.esEquipoDeLaboratorio("LAB-LAPTOP-01")).isTrue();
        assertThat(CalculadoraCosto.esEquipoDeLaboratorio("LABORATORIO-01")).isFalse();
        assertThat(CalculadoraCosto.esEquipoDeLaboratorio("PROY-LAB-01")).isFalse();
    }

    @Test
    @DisplayName("El recargo depende del día de la fecha de inicio")
    void detectaElSabado() {
        assertThat(CalculadoraCosto.aplicaRecargoDeSabado(SABADO_09_00)).isTrue();
        assertThat(CalculadoraCosto.aplicaRecargoDeSabado(JUEVES_09_00)).isFalse();
    }
}
