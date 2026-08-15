package com.techlab.reservas.domain.port.in;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Estructura de salida de los casos de uso.
 *
 * <p>Existe para que la raíz de agregado {@link Reserva} no se filtre hacia los adaptadores:
 * el controlador REST trabaja con esta vista de solo lectura y no puede invocar comportamiento
 * del dominio por accidente.</p>
 */
public record ReservaResponse(UUID id,
                              String codigoEquipo,
                              String solicitante,
                              LocalDateTime fechaInicio,
                              LocalDateTime fechaFin,
                              BigDecimal tarifaPorHora,
                              BigDecimal costoTotal,
                              EstadoReserva estado,
                              LocalDateTime fechaCreacion) {

    public static ReservaResponse desde(Reserva reserva) {
        return new ReservaResponse(
                reserva.id(),
                reserva.codigoEquipo(),
                reserva.solicitante(),
                reserva.fechaInicio(),
                reserva.fechaFin(),
                reserva.tarifaPorHora(),
                reserva.costoTotal(),
                reserva.estado(),
                reserva.fechaCreacion());
    }
}
