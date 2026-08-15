package com.techlab.reservas.infrastructure.adapter.in.rest;

import com.techlab.reservas.domain.model.EstadoReserva;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Convierte el parámetro {@code ?estado=} en el enumerado del dominio tolerando espacios y
 * minúsculas ({@code activa}, {@code ACTIVA} y {@code  Activa } son equivalentes).
 *
 * <p>Si el valor no corresponde a ningún estado, Spring envuelve el fallo en
 * {@code MethodArgumentTypeMismatchException} y el manejador global devuelve un 400.</p>
 */
@Component
public class EstadoReservaConverter implements Converter<String, EstadoReserva> {

    @Override
    public EstadoReserva convert(String valor) {
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        if (normalizado.isEmpty()) {
            return null;
        }
        return EstadoReserva.valueOf(normalizado);
    }
}
