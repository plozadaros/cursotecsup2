package com.techlab.reservas.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Servicio de dominio puro que calcula el costo de una reserva.
 *
 * <p>El orden de las operaciones está fijado por el enunciado y no debe alterarse:</p>
 * <ol>
 *   <li>duración en bloques de 30 minutos;</li>
 *   <li>costo base = horas × tarifa por hora;</li>
 *   <li>recargo del 20 % si la fecha de inicio cae sábado;</li>
 *   <li>descuento del 10 % si el código empieza por {@code LAB-};</li>
 *   <li>redondeo final a dos decimales con {@code HALF_UP}.</li>
 * </ol>
 *
 * <p>El redondeo se aplica una sola vez, al final, para que el resultado no dependa de
 * redondeos intermedios. Es el único lugar del sistema donde se calcula el precio.</p>
 */
public final class CalculadoraCosto {

    private CalculadoraCosto() {
        throw new AssertionError("Servicio de dominio sin estado: no se instancia");
    }

    /**
     * @param codigoEquipo  código ya normalizado (mayúsculas y sin espacios laterales)
     * @param fechaInicio   inicio de la reserva
     * @param fechaFin      fin de la reserva
     * @param tarifaPorHora tarifa por hora, mayor que cero
     * @return costo total con dos decimales
     */
    public static BigDecimal calcular(String codigoEquipo,
                                      LocalDateTime fechaInicio,
                                      LocalDateTime fechaFin,
                                      BigDecimal tarifaPorHora) {
        Objects.requireNonNull(codigoEquipo, "El código del equipo es obligatorio");
        Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria");
        Objects.requireNonNull(fechaFin, "La fecha de fin es obligatoria");
        Objects.requireNonNull(tarifaPorHora, "La tarifa por hora es obligatoria");

        BigDecimal costo = costoBase(fechaInicio, fechaFin, tarifaPorHora);

        if (aplicaRecargoDeSabado(fechaInicio)) {
            costo = costo.multiply(PoliticaReservas.FACTOR_RECARGO_SABADO);
        }
        if (esEquipoDeLaboratorio(codigoEquipo)) {
            costo = costo.multiply(PoliticaReservas.FACTOR_DESCUENTO_LABORATORIO);
        }
        return costo.setScale(PoliticaReservas.ESCALA_MONETARIA, PoliticaReservas.MODO_REDONDEO);
    }

    /** Número de bloques de 30 minutos que ocupa la reserva. */
    public static long bloquesDeMediaHora(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return Duration.between(fechaInicio, fechaFin).toMinutes() / PoliticaReservas.MINUTOS_POR_BLOQUE;
    }

    /** Regla 8: los equipos de laboratorio se identifican por el prefijo del código. */
    public static boolean esEquipoDeLaboratorio(String codigoEquipoNormalizado) {
        return codigoEquipoNormalizado != null
                && codigoEquipoNormalizado.startsWith(PoliticaReservas.PREFIJO_LABORATORIO);
    }

    /** Regla 9: el recargo depende del día de la fecha de inicio. */
    public static boolean aplicaRecargoDeSabado(LocalDateTime fechaInicio) {
        return fechaInicio.getDayOfWeek() == PoliticaReservas.DIA_CON_RECARGO;
    }

    private static BigDecimal costoBase(LocalDateTime fechaInicio,
                                        LocalDateTime fechaFin,
                                        BigDecimal tarifaPorHora) {
        BigDecimal horas = BigDecimal.valueOf(bloquesDeMediaHora(fechaInicio, fechaFin))
                .multiply(PoliticaReservas.HORAS_POR_BLOQUE);
        return horas.multiply(tarifaPorHora);
    }
}
