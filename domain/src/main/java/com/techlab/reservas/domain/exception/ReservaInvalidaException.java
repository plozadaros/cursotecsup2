package com.techlab.reservas.domain.exception;

/**
 * Los datos recibidos no permiten construir una reserva válida.
 *
 * <p>Agrupa todas las reglas que se deciden mirando únicamente los datos de la propia reserva
 * (código, solicitante, fechas, duración, calendario, horario de atención y tarifa).
 * La infraestructura la traduce a {@code 400 Bad Request}.</p>
 */
public class ReservaInvalidaException extends DominioException {

    public ReservaInvalidaException(CodigoError codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
