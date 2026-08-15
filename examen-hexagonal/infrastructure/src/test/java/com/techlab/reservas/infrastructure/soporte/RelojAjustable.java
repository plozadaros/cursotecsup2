package com.techlab.reservas.infrastructure.soporte;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Reloj de pruebas que la batería puede mover a voluntad.
 *
 * <p>Sustituye al {@link Clock} de producción en las pruebas de integración. Gracias a él se
 * pueden ejercitar por HTTP reglas como «cancelar con menos de dos horas de anticipación» sin
 * esperar ni fabricar datos inconsistentes.</p>
 */
public class RelojAjustable extends Clock {

    private final ZoneId zona;
    private volatile Instant instante;

    public RelojAjustable(LocalDateTime momentoInicial) {
        this.zona = ZoneOffset.UTC;
        this.instante = momentoInicial.toInstant(ZoneOffset.UTC);
    }

    private RelojAjustable(Instant instante, ZoneId zona) {
        this.instante = instante;
        this.zona = zona;
    }

    public void mover(LocalDateTime nuevoMomento) {
        this.instante = nuevoMomento.toInstant(ZoneOffset.UTC);
    }

    @Override
    public ZoneId getZone() {
        return zona;
    }

    @Override
    public Clock withZone(ZoneId zona) {
        return new RelojAjustable(instante, zona);
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
