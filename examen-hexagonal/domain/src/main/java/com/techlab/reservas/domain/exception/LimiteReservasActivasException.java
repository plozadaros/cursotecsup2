package com.techlab.reservas.domain.exception;

/**
 * El solicitante alcanzó el máximo de reservas futuras activas permitidas.
 *
 * <p>Es un conflicto con el estado actual del sistema —no un error de formato— por lo que la
 * infraestructura la traduce a {@code 409 Conflict}.</p>
 */
public class LimiteReservasActivasException extends DominioException {

    public LimiteReservasActivasException(String solicitante, int maximo) {
        super(CodigoError.LIMITE_RESERVAS_ACTIVAS,
                "El solicitante " + solicitante + " ya tiene " + maximo
                        + " reservas futuras activas, que es el máximo permitido");
    }
}
