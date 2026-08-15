package com.techlab.reservas.infrastructure.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

/**
 * Formato único de error de la API:
 *
 * <pre>
 * {
 *   "codigo": "HORARIO_NO_DISPONIBLE",
 *   "mensaje": "El equipo LAB-LAPTOP-01 ya está reservado en el horario solicitado",
 *   "fecha": "2026-08-14T16:00:00"
 * }
 * </pre>
 *
 * <p>Todas las respuestas de error —de negocio, de validación o inesperadas— usan esta misma
 * estructura, de modo que un cliente puede tratarlas de forma homogénea.</p>
 */
public record ErrorResponse(

        String codigo,
        String mensaje,

        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss")
        LocalDateTime fecha) {
}
