package com.techlab.reservas.domain.exception;

import java.util.UUID;

/**
 * La cancelación llegó demasiado tarde respecto al inicio de la reserva.
 *
 * <p>La petición es correcta y la reserva existe y está activa: lo que impide procesarla es una
 * regla temporal. La infraestructura la traduce a {@code 422 Unprocessable Entity}.</p>
 */
public class CancelacionFueraDePlazoException extends DominioException {

    public CancelacionFueraDePlazoException(UUID id, long horasMinimas) {
        super(CodigoError.CANCELACION_FUERA_DE_PLAZO,
                "La reserva " + id + " solo puede cancelarse con al menos " + horasMinimas
                        + " horas de anticipación a su fecha de inicio");
    }
}
