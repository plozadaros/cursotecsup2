package com.techlab.reservas.domain.exception;

/**
 * El equipo ya tiene una reserva activa que se superpone con el horario solicitado.
 * La infraestructura la traduce a {@code 409 Conflict}.
 */
public class HorarioNoDisponibleException extends DominioException {

    public HorarioNoDisponibleException(String codigoEquipo) {
        super(CodigoError.HORARIO_NO_DISPONIBLE,
                "El equipo " + codigoEquipo + " ya está reservado en el horario solicitado");
    }
}
