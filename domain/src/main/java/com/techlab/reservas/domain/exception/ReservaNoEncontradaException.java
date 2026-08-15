package com.techlab.reservas.domain.exception;

import java.util.UUID;

/**
 * No existe ninguna reserva con el identificador solicitado.
 * La infraestructura la traduce a {@code 404 Not Found}.
 */
public class ReservaNoEncontradaException extends DominioException {

    public ReservaNoEncontradaException(UUID id) {
        super(CodigoError.RESERVA_NO_ENCONTRADA, "No existe una reserva con el identificador " + id);
    }
}
