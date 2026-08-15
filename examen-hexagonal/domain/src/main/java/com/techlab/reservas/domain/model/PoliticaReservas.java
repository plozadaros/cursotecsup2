package com.techlab.reservas.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;

/**
 * Parámetros del negocio de TechLab en un único lugar.
 *
 * <p>Cada constante corresponde a una regla del enunciado. Tenerlas centralizadas evita números
 * mágicos repartidos por el código y permite que las pruebas se lean como el reglamento.</p>
 */
public final class PoliticaReservas {

    /** Regla 14: el centro atiende desde esta hora. */
    public static final LocalTime HORA_APERTURA = LocalTime.of(8, 0);

    /** Regla 14: toda reserva debe terminar como máximo a esta hora, el mismo día. */
    public static final LocalTime HORA_CIERRE = LocalTime.of(20, 0);

    /** Regla 13: el centro permanece cerrado este día. */
    public static final DayOfWeek DIA_CERRADO = DayOfWeek.SUNDAY;

    /** Regla 4: duración mínima de una reserva. */
    public static final Duration DURACION_MINIMA = Duration.ofHours(1);

    /** Regla 4: duración máxima de una reserva. */
    public static final Duration DURACION_MAXIMA = Duration.ofHours(8);

    /** Regla 11: anticipación mínima entre "ahora" y el inicio de la reserva. */
    public static final Duration ANTICIPACION_MINIMA = Duration.ofHours(2);

    /** Regla 12: no se acepta reservar con más de este número de días de anticipación. */
    public static final int DIAS_MAXIMOS_DE_ANTICIPACION = 30;

    /** Regla 15: los minutos de inicio y fin deben caer en bloques de esta duración. */
    public static final int MINUTOS_POR_BLOQUE = 30;

    /** Equivalencia en horas de un bloque, usada para calcular el costo base. */
    public static final BigDecimal HORAS_POR_BLOQUE = new BigDecimal("0.5");

    /** Regla 16: máximo de reservas futuras en estado ACTIVA por solicitante. */
    public static final int MAXIMO_RESERVAS_FUTURAS_ACTIVAS = 3;

    /** Regla de cancelación 3: anticipación mínima para poder cancelar. */
    public static final Duration ANTICIPACION_MINIMA_CANCELACION = Duration.ofHours(2);

    /** Regla 8: prefijo de los equipos de laboratorio, que reciben descuento. */
    public static final String PREFIJO_LABORATORIO = "LAB-";

    /** Regla 8: descuento del 10 % expresado como factor multiplicativo. */
    public static final BigDecimal FACTOR_DESCUENTO_LABORATORIO = new BigDecimal("0.90");

    /** Regla 9: recargo del 20 % de los sábados expresado como factor multiplicativo. */
    public static final BigDecimal FACTOR_RECARGO_SABADO = new BigDecimal("1.20");

    /** Regla 9: día con recargo. */
    public static final DayOfWeek DIA_CON_RECARGO = DayOfWeek.SATURDAY;

    /** Regla 10: los importes se guardan con dos decimales... */
    public static final int ESCALA_MONETARIA = 2;

    /** Regla 10: ...redondeando siempre con HALF_UP. */
    public static final RoundingMode MODO_REDONDEO = RoundingMode.HALF_UP;

    /** Límite técnico alineado con la columna de la base de datos. */
    public static final int LONGITUD_MAXIMA_CODIGO_EQUIPO = 60;

    /** Límite técnico alineado con la columna de la base de datos. */
    public static final int LONGITUD_MAXIMA_SOLICITANTE = 120;

    private PoliticaReservas() {
        throw new AssertionError("Clase de constantes: no se instancia");
    }
}
