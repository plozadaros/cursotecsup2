package com.techlab.reservas.infrastructure.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Cuerpo JSON devuelto por la API para una reserva.
 *
 * <p>El formato de las fechas se fija aquí, en el borde HTTP, para que el contrato publicado
 * ({@code 2026-09-10T09:00:00}) no dependa de los valores por defecto del serializador.</p>
 */
public record ReservaHttpResponse(

        UUID id,
        String codigoEquipo,
        String solicitante,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fechaInicio,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fechaFin,

        BigDecimal tarifaPorHora,
        BigDecimal costoTotal,
        String estado,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fechaCreacion) {
}
