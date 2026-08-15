package com.techlab.reservas.domain.port.out;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Puerto de salida hacia el almacenamiento de reservas.
 *
 * <p>Está expresado en el lenguaje del negocio y con tipos del dominio: no aparecen aquí
 * {@code JpaRepository}, SQL, documentos ni entidades de persistencia. Gracias a eso, el mismo
 * contrato lo satisfacen el adaptador de PostgreSQL, el de MongoDB y el doble de prueba
 * en memoria que usan los tests de la capa de aplicación.</p>
 */
public interface ReservaRepositoryPort {

    /** Guarda una reserva nueva o actualiza una existente y devuelve el estado persistido. */
    Reserva guardar(Reserva reserva);

    Optional<Reserva> buscarPorId(UUID id);

    /**
     * Lista reservas aplicando filtros opcionales.
     *
     * @param codigoEquipo código normalizado o {@code null} para no filtrar
     * @param estado       estado o {@code null} para no filtrar
     */
    List<Reserva> buscar(String codigoEquipo, EstadoReserva estado);

    /**
     * Indica si el equipo ya tiene una reserva <b>activa</b> que se solape con el intervalo dado.
     *
     * <p>El criterio de solapamiento es {@code nuevoInicio < finExistente AND nuevoFin > inicioExistente},
     * de modo que dos reservas consecutivas (09:00–10:00 y 10:00–11:00) no se consideran superpuestas.</p>
     */
    boolean existeSuperposicion(String codigoEquipo, LocalDateTime fechaInicio, LocalDateTime fechaFin);

    /**
     * Cuenta las reservas <b>activas</b> del solicitante cuyo inicio es posterior a {@code fechaActual}.
     * La comparación del nombre no distingue entre mayúsculas y minúsculas (regla 18).
     */
    long contarReservasFuturasActivas(String solicitante, LocalDateTime fechaActual);
}
