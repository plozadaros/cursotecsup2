package com.techlab.reservas.application.doble;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Doble de prueba del puerto de persistencia.
 *
 * <p>Su existencia es la demostración práctica de la arquitectura hexagonal: el caso de uso se
 * ejecuta completo —con todas sus reglas— contra este mapa en memoria, sin Spring, sin JPA y sin
 * base de datos. El adaptador real y este doble cumplen exactamente el mismo contrato, incluida
 * la semántica de solapamiento y el conteo insensible a mayúsculas.</p>
 */
public class RepositorioReservasEnMemoria implements ReservaRepositoryPort {

    private final Map<UUID, Reserva> almacen = new LinkedHashMap<>();

    @Override
    public Reserva guardar(Reserva reserva) {
        almacen.put(reserva.id(), reserva);
        return reserva;
    }

    @Override
    public Optional<Reserva> buscarPorId(UUID id) {
        return Optional.ofNullable(almacen.get(id));
    }

    @Override
    public List<Reserva> buscar(String codigoEquipo, EstadoReserva estado) {
        return almacen.values().stream()
                .filter(reserva -> codigoEquipo == null || reserva.codigoEquipo().equals(codigoEquipo))
                .filter(reserva -> estado == null || reserva.estado() == estado)
                .sorted(Comparator.comparing(Reserva::fechaInicio))
                .toList();
    }

    @Override
    public boolean existeSuperposicion(String codigoEquipo, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return almacen.values().stream()
                .filter(reserva -> reserva.codigoEquipo().equals(codigoEquipo))
                .filter(Reserva::bloqueaHorario)
                .anyMatch(reserva -> fechaInicio.isBefore(reserva.fechaFin())
                        && fechaFin.isAfter(reserva.fechaInicio()));
    }

    @Override
    public long contarReservasFuturasActivas(String solicitante, LocalDateTime fechaActual) {
        return almacen.values().stream()
                .filter(reserva -> reserva.solicitante().equalsIgnoreCase(solicitante))
                .filter(Reserva::bloqueaHorario)
                .filter(reserva -> reserva.fechaInicio().isAfter(fechaActual))
                .count();
    }

    public int cantidadAlmacenada() {
        return almacen.size();
    }
}
