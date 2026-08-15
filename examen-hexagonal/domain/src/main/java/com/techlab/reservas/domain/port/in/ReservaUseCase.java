package com.techlab.reservas.domain.port.in;

import com.techlab.reservas.domain.exception.CancelacionFueraDePlazoException;
import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.exception.LimiteReservasActivasException;
import com.techlab.reservas.domain.exception.ReservaInvalidaException;
import com.techlab.reservas.domain.exception.ReservaNoEncontradaException;
import com.techlab.reservas.domain.exception.ReservaYaCanceladaException;

import java.util.List;
import java.util.UUID;

/**
 * Puerto de entrada: todo lo que el mundo exterior puede pedirle al sistema de reservas.
 *
 * <p>Cualquier adaptador de entrada —el controlador REST, una tarea programada o una interfaz de
 * consola— depende de esta interfaz y nunca del servicio concreto ni del repositorio.</p>
 */
public interface ReservaUseCase {

    /**
     * Registra una reserva nueva.
     *
     * @throws ReservaInvalidaException        si los datos incumplen una regla del modelo
     * @throws HorarioNoDisponibleException    si el equipo ya está reservado en ese horario
     * @throws LimiteReservasActivasException  si el solicitante superó el máximo de reservas futuras
     */
    ReservaResponse crear(CrearReservaCommand comando);

    /**
     * Devuelve una reserva por su identificador.
     *
     * @throws ReservaNoEncontradaException si no existe
     */
    ReservaResponse obtenerPorId(UUID id);

    /** Lista las reservas que cumplen los filtros indicados, ordenadas por fecha de inicio. */
    List<ReservaResponse> listar(FiltroReservasQuery filtro);

    /**
     * Cancela una reserva activa sin borrarla.
     *
     * @throws ReservaNoEncontradaException     si no existe
     * @throws ReservaYaCanceladaException      si ya estaba cancelada
     * @throws CancelacionFueraDePlazoException si faltan menos de dos horas para el inicio
     */
    ReservaResponse cancelar(UUID id);
}
