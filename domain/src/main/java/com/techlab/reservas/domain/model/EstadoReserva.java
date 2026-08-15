package com.techlab.reservas.domain.model;

/**
 * Estados posibles del ciclo de vida de una reserva.
 *
 * <p>El ciclo es deliberadamente corto: una reserva nace {@link #ACTIVA} y solo puede avanzar
 * hacia {@link #CANCELADA}. No existe el borrado físico ni el regreso a un estado anterior.</p>
 */
public enum EstadoReserva {

    /** La reserva ocupa el horario del equipo y bloquea nuevas reservas superpuestas. */
    ACTIVA,

    /** La reserva fue anulada; conserva su costo original y libera el horario que ocupaba. */
    CANCELADA;

    public boolean esActiva() {
        return this == ACTIVA;
    }

    /**
     * Única transición válida del modelo. Se expresa aquí para que la regla viva en el dominio
     * y no en la entidad de persistencia ni en el controlador.
     */
    public boolean permiteTransicionA(EstadoReserva destino) {
        return this == ACTIVA && destino == CANCELADA;
    }
}
