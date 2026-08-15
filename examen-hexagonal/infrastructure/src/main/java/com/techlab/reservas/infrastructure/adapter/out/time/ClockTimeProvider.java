package com.techlab.reservas.infrastructure.adapter.out.time;

import com.techlab.reservas.domain.port.out.TimeProvider;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Adaptador de salida del puerto de tiempo, basado en {@link Clock}.
 *
 * <p>Es la única clase de todo el sistema autorizada a preguntar la hora al entorno. En las
 * pruebas se sustituye el {@link Clock} por uno fijo y las reglas temporales dejan de depender
 * del momento en que se ejecuta la batería.</p>
 */
public class ClockTimeProvider implements TimeProvider {

    private final Clock reloj;

    public ClockTimeProvider(Clock reloj) {
        this.reloj = Objects.requireNonNull(reloj, "El reloj es obligatorio");
    }

    @Override
    public LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }
}
