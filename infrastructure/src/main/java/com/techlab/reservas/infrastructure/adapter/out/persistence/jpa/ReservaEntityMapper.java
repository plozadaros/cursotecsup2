package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.NormalizadorTexto;
import com.techlab.reservas.domain.model.Reserva;
import org.springframework.stereotype.Component;

/**
 * Traduce entre la raíz de agregado del dominio y la entidad JPA.
 *
 * <p>Al reconstruir usa {@link Reserva#reconstruir}, que no vuelve a aplicar las reglas temporales:
 * una reserva del año pasado sigue siendo válida aunque hoy no cumpliría la anticipación mínima.</p>
 */
@Component
public class ReservaEntityMapper {

    public ReservaEntity aEntidad(Reserva reserva) {
        return new ReservaEntity(
                reserva.id(),
                reserva.codigoEquipo(),
                reserva.solicitante(),
                NormalizadorTexto.claveDeBusquedaSolicitante(reserva.solicitante()),
                reserva.fechaInicio(),
                reserva.fechaFin(),
                reserva.tarifaPorHora(),
                reserva.costoTotal(),
                reserva.estado().name(),
                reserva.fechaCreacion());
    }

    public Reserva aDominio(ReservaEntity entidad) {
        return Reserva.reconstruir(
                entidad.getId(),
                entidad.getCodigoEquipo(),
                entidad.getSolicitante(),
                entidad.getFechaInicio(),
                entidad.getFechaFin(),
                entidad.getTarifaPorHora(),
                entidad.getCostoTotal(),
                EstadoReserva.valueOf(entidad.getEstado()),
                entidad.getFechaCreacion());
    }
}
