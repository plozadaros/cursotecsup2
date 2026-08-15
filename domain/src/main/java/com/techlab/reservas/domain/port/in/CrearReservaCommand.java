package com.techlab.reservas.domain.port.in;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Datos de entrada del caso de uso «crear reserva».
 *
 * <p>Es un contrato del dominio, no un DTO de HTTP: llega con los valores tal como los escribió
 * el usuario (sin normalizar) y es el modelo de dominio quien decide si son aceptables.</p>
 */
public record CrearReservaCommand(String codigoEquipo,
                                  String solicitante,
                                  LocalDateTime fechaInicio,
                                  LocalDateTime fechaFin,
                                  BigDecimal tarifaPorHora) {
}
