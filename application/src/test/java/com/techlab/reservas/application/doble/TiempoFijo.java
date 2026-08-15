package com.techlab.reservas.application.doble;

import com.techlab.reservas.domain.port.out.TimeProvider;

import java.time.LocalDateTime;

/**
 * Reloj controlado por la prueba.
 *
 * <p>Permite avanzar el tiempo a voluntad para comprobar las reglas de anticipación y de plazo de
 * cancelación sin esperas ni resultados que cambien según el día en que se ejecute la batería.</p>
 */
public class TiempoFijo implements TimeProvider {

    private LocalDateTime instante;

    public TiempoFijo(LocalDateTime instante) {
        this.instante = instante;
    }

    @Override
    public LocalDateTime ahora() {
        return instante;
    }

    public void mover(LocalDateTime nuevoInstante) {
        this.instante = nuevoInstante;
    }
}
