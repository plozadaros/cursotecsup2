package com.techlab.reservas.infrastructure.adapter.in.rest;

import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.infrastructure.adapter.in.rest.dto.CrearReservaRequest;
import com.techlab.reservas.infrastructure.adapter.in.rest.dto.ReservaHttpResponse;

/**
 * Traduce entre el mundo HTTP y el lenguaje de los casos de uso.
 *
 * <p>Gracias a este mapeador el controlador se limita a recibir, delegar y responder: no conoce
 * el modelo de dominio ni copia reglas de negocio.</p>
 */
final class ReservaRestMapper {

    private ReservaRestMapper() {
    }

    static CrearReservaCommand aComando(CrearReservaRequest peticion) {
        return new CrearReservaCommand(
                peticion.codigoEquipo(),
                peticion.solicitante(),
                peticion.fechaInicio(),
                peticion.fechaFin(),
                peticion.tarifaPorHora());
    }

    static ReservaHttpResponse aRespuestaHttp(ReservaResponse reserva) {
        return new ReservaHttpResponse(
                reserva.id(),
                reserva.codigoEquipo(),
                reserva.solicitante(),
                reserva.fechaInicio(),
                reserva.fechaFin(),
                reserva.tarifaPorHora(),
                reserva.costoTotal(),
                reserva.estado().name(),
                reserva.fechaCreacion());
    }
}
