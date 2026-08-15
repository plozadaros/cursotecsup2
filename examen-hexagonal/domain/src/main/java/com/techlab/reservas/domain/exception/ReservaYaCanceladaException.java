package com.techlab.reservas.domain.exception;

import com.techlab.reservas.domain.model.EstadoReserva;

import java.util.UUID;

/**
 * Se intentó una transición de estado inválida, típicamente cancelar dos veces la misma reserva.
 * La infraestructura la traduce a {@code 409 Conflict}.
 */
public class ReservaYaCanceladaException extends DominioException {

    public ReservaYaCanceladaException(UUID id, EstadoReserva estadoActual) {
        super(CodigoError.RESERVA_YA_CANCELADA,
                "La reserva " + id + " no se puede cancelar porque su estado es " + estadoActual);
    }
}
