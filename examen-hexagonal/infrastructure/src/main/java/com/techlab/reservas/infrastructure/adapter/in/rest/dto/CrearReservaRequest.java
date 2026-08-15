package com.techlab.reservas.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Cuerpo JSON de {@code POST /api/v1/reservas}.
 *
 * <p>Las anotaciones de validación solo atajan peticiones mal formadas para devolver un 400 claro
 * y barato. No son la fuente de verdad: las mismas invariantes están protegidas en el modelo de
 * dominio, de modo que la reserva sigue siendo imposible de crear en un estado inválido aunque se
 * invoque el caso de uso desde otro adaptador.</p>
 */
public record CrearReservaRequest(

        @NotBlank(message = "el código del equipo es obligatorio")
        @Size(max = 60, message = "el código del equipo admite como máximo 60 caracteres")
        String codigoEquipo,

        @NotBlank(message = "el nombre del solicitante es obligatorio")
        @Size(max = 120, message = "el nombre del solicitante admite como máximo 120 caracteres")
        String solicitante,

        @NotNull(message = "la fecha de inicio es obligatoria")
        LocalDateTime fechaInicio,

        @NotNull(message = "la fecha de fin es obligatoria")
        LocalDateTime fechaFin,

        @NotNull(message = "la tarifa por hora es obligatoria")
        @DecimalMin(value = "0.00", inclusive = false, message = "la tarifa por hora debe ser mayor que cero")
        BigDecimal tarifaPorHora) {
}
