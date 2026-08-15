package com.techlab.reservas.infrastructure.adapter.out.persistence.mongo;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de salida sobre MongoDB (bonificación del examen).
 *
 * <p>Implementa exactamente el mismo puerto que el adaptador relacional. Para cambiar de
 * tecnología basta con arrancar la aplicación con {@code --spring.profiles.active=mongo}:
 * ni el dominio ni los casos de uso se modifican.</p>
 */
@Repository
@Profile("mongo")
public class ReservaMongoAdapter implements ReservaRepositoryPort {

    private static final String CAMPO_CODIGO_EQUIPO = "codigoEquipo";
    private static final String CAMPO_SOLICITANTE_BUSQUEDA = "solicitanteBusqueda";
    private static final String CAMPO_ESTADO = "estado";
    private static final String CAMPO_FECHA_INICIO = "fechaInicio";
    private static final String CAMPO_FECHA_FIN = "fechaFin";

    private final MongoTemplate mongoTemplate;
    private final ReservaDocumentMapper mapeador;

    public ReservaMongoAdapter(MongoTemplate mongoTemplate, ReservaDocumentMapper mapeador) {
        this.mongoTemplate = mongoTemplate;
        this.mapeador = mapeador;
    }

    @Override
    public Reserva guardar(Reserva reserva) {
        return mapeador.aDominio(mongoTemplate.save(mapeador.aDocumento(reserva)));
    }

    @Override
    public Optional<Reserva> buscarPorId(UUID id) {
        return Optional.ofNullable(mongoTemplate.findById(id, ReservaDocument.class))
                .map(mapeador::aDominio);
    }

    @Override
    public List<Reserva> buscar(String codigoEquipo, EstadoReserva estado) {
        Query consulta = new Query().with(Sort.by(Sort.Direction.ASC, CAMPO_FECHA_INICIO));
        if (codigoEquipo != null) {
            consulta.addCriteria(Criteria.where(CAMPO_CODIGO_EQUIPO).is(codigoEquipo));
        }
        if (estado != null) {
            consulta.addCriteria(Criteria.where(CAMPO_ESTADO).is(estado.name()));
        }
        return mongoTemplate.find(consulta, ReservaDocument.class)
                .stream()
                .map(mapeador::aDominio)
                .toList();
    }

    @Override
    public boolean existeSuperposicion(String codigoEquipo, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        // nuevoInicio < finExistente  AND  nuevoFin > inicioExistente
        Query consulta = new Query(Criteria.where(CAMPO_CODIGO_EQUIPO).is(codigoEquipo)
                .and(CAMPO_ESTADO).is(EstadoReserva.ACTIVA.name())
                .and(CAMPO_FECHA_FIN).gt(fechaInicio)
                .and(CAMPO_FECHA_INICIO).lt(fechaFin));
        return mongoTemplate.exists(consulta, ReservaDocument.class);
    }

    @Override
    public long contarReservasFuturasActivas(String solicitante, LocalDateTime fechaActual) {
        Query consulta = new Query(Criteria.where(CAMPO_SOLICITANTE_BUSQUEDA)
                .is(mapeador.claveDeBusqueda(solicitante))
                .and(CAMPO_ESTADO).is(EstadoReserva.ACTIVA.name())
                .and(CAMPO_FECHA_INICIO).gt(fechaActual));
        return mongoTemplate.count(consulta, ReservaDocument.class);
    }
}
