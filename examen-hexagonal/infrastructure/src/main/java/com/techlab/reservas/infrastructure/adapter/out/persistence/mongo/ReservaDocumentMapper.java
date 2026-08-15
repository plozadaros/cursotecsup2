package com.techlab.reservas.infrastructure.adapter.out.persistence.mongo;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.NormalizadorTexto;
import com.techlab.reservas.domain.model.Reserva;
import org.springframework.stereotype.Component;

/**
 * Traduce entre la raíz de agregado del dominio y el documento de MongoDB.
 *
 * <p>El dominio no cambia una línea al cambiar de tecnología de persistencia: la diferencia entre
 * una fila y un documento queda encapsulada en este mapeador y en {@link ReservaMongoAdapter}.</p>
 */
@Component
public class ReservaDocumentMapper {

    public ReservaDocument aDocumento(Reserva reserva) {
        return new ReservaDocument(
                reserva.id(),
                reserva.codigoEquipo(),
                reserva.solicitante(),
                claveDeBusqueda(reserva.solicitante()),
                reserva.fechaInicio(),
                reserva.fechaFin(),
                reserva.tarifaPorHora(),
                reserva.costoTotal(),
                reserva.estado().name(),
                reserva.fechaCreacion());
    }

    public Reserva aDominio(ReservaDocument documento) {
        return Reserva.reconstruir(
                documento.getId(),
                documento.getCodigoEquipo(),
                documento.getSolicitante(),
                documento.getFechaInicio(),
                documento.getFechaFin(),
                documento.getTarifaPorHora(),
                documento.getCostoTotal(),
                EstadoReserva.valueOf(documento.getEstado()),
                documento.getFechaCreacion());
    }

    /**
     * Clave en minúsculas que permite contar reservas por solicitante sin distinguir mayúsculas.
     * Es la misma regla —y el mismo método del dominio— que usa el adaptador relacional.
     */
    public String claveDeBusqueda(String solicitante) {
        return NormalizadorTexto.claveDeBusquedaSolicitante(solicitante);
    }
}
