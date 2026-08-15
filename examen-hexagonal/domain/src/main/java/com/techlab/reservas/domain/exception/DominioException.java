package com.techlab.reservas.domain.exception;

import java.util.Objects;

/**
 * Raíz de todas las excepciones de negocio.
 *
 * <p>Es una excepción no comprobada porque representa una violación de una regla, no un fallo
 * recuperable. No conoce HTTP: transporta un {@link CodigoError} y un mensaje para personas,
 * y es la infraestructura quien decide el estado de la respuesta.</p>
 */
public abstract class DominioException extends RuntimeException {

    private final transient CodigoError codigo;

    protected DominioException(CodigoError codigo, String mensaje) {
        super(mensaje);
        this.codigo = Objects.requireNonNull(codigo, "El código de error es obligatorio");
    }

    public CodigoError codigo() {
        return codigo;
    }
}
