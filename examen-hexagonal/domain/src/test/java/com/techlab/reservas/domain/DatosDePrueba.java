package com.techlab.reservas.domain;

import com.techlab.reservas.domain.port.in.CrearReservaCommand;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Calendario fijo compartido por las pruebas del dominio.
 *
 * <p>Todas las fechas son constantes y el «ahora» se inyecta: la batería da el mismo resultado
 * hoy, un domingo por la noche o dentro de tres años.</p>
 *
 * <pre>
 *   lunes 2026-09-07 10:00  ->  AHORA
 *   jueves 2026-09-10       ->  día hábil de referencia
 *   sábado 2026-09-12       ->  recargo del 20 %
 *   domingo 2026-09-13      ->  centro cerrado
 *   miércoles 2026-10-07    ->  exactamente 30 días después de AHORA
 * </pre>
 */
public final class DatosDePrueba {

    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);
    public static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    public static final LocalDateTime JUEVES_13_00 = LocalDateTime.of(2026, 9, 10, 13, 0);
    public static final LocalDateTime SABADO_09_00 = LocalDateTime.of(2026, 9, 12, 9, 0);
    public static final LocalDateTime SABADO_11_00 = LocalDateTime.of(2026, 9, 12, 11, 0);
    public static final LocalDateTime DOMINGO_09_00 = LocalDateTime.of(2026, 9, 13, 9, 0);
    public static final LocalDateTime DOMINGO_11_00 = LocalDateTime.of(2026, 9, 13, 11, 0);
    public static final LocalDateTime LIMITE_30_DIAS = LocalDateTime.of(2026, 10, 7, 10, 0);

    public static final BigDecimal TARIFA_50 = new BigDecimal("50.00");

    private DatosDePrueba() {
    }

    /** Reserva válida de referencia: jueves de 09:00 a 13:00, equipo sin descuento. */
    public static CrearReservaCommand comandoValido() {
        return new CrearReservaCommand("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00, TARIFA_50);
    }

    public static CrearReservaCommand comando(String codigoEquipo,
                                              LocalDateTime inicio,
                                              LocalDateTime fin) {
        return new CrearReservaCommand(codigoEquipo, "Ana Torres", inicio, fin, TARIFA_50);
    }

    public static CrearReservaCommand comando(String codigoEquipo,
                                              LocalDateTime inicio,
                                              LocalDateTime fin,
                                              BigDecimal tarifa) {
        return new CrearReservaCommand(codigoEquipo, "Ana Torres", inicio, fin, tarifa);
    }
}
