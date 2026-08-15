package com.techlab.reservas.domain.port.out;

import java.time.LocalDateTime;

/**
 * Puerto de salida para obtener la fecha y hora actual.
 *
 * <p>Ninguna clase de dominio o de aplicación llama a {@code LocalDateTime.now()}: siempre pasan
 * por este puerto. En producción lo implementa un adaptador basado en {@link java.time.Clock};
 * en las pruebas se sustituye por un reloj fijo, lo que vuelve determinísticas las reglas de
 * anticipación, de reservas futuras y de plazo de cancelación.</p>
 */
@FunctionalInterface
public interface TimeProvider {

    LocalDateTime ahora();
}
