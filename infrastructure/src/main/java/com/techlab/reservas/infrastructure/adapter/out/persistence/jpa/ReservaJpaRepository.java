package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Repositorio Spring Data. Es un detalle técnico y por eso nadie fuera de este paquete lo conoce:
 * el caso de uso solo ve {@code ReservaRepositoryPort}, implementado por {@link ReservaJpaAdapter}.
 */
public interface ReservaJpaRepository extends JpaRepository<ReservaEntity, UUID> {

    /**
     * Listado con filtros opcionales: un parámetro nulo desactiva su condición.
     */
    @Query("""
            select r from ReservaEntity r
            where (:codigoEquipo is null or r.codigoEquipo = :codigoEquipo)
              and (:estado is null or r.estado = :estado)
            order by r.fechaInicio asc, r.fechaCreacion asc
            """)
    List<ReservaEntity> buscarPorFiltros(@Param("codigoEquipo") String codigoEquipo,
                                         @Param("estado") String estado);

    /**
     * Cuenta las reservas activas del equipo que se solapan con el intervalo indicado.
     *
     * <p>Los extremos son estrictos ({@code <} y {@code >}), de manera que 09:00–10:00 y
     * 10:00–11:00 conviven sin conflicto.</p>
     */
    @Query("""
            select count(r) from ReservaEntity r
            where r.codigoEquipo = :codigoEquipo
              and r.estado = :estadoActiva
              and :fechaInicio < r.fechaFin
              and :fechaFin > r.fechaInicio
            """)
    long contarSuperpuestas(@Param("codigoEquipo") String codigoEquipo,
                            @Param("fechaInicio") LocalDateTime fechaInicio,
                            @Param("fechaFin") LocalDateTime fechaFin,
                            @Param("estadoActiva") String estadoActiva);

    /**
     * Cuenta las reservas activas del solicitante que todavía no han comenzado.
     *
     * <p>La comparación no distingue mayúsculas de minúsculas (regla 18) porque se hace contra
     * la clave de búsqueda ya normalizada, no con {@code lower()} sobre la columna: así el
     * índice {@code idx_reservas_solicitante_busqueda} sí puede resolver la consulta.</p>
     */
    @Query("""
            select count(r) from ReservaEntity r
            where r.solicitanteBusqueda = :solicitanteBusqueda
              and r.estado = :estadoActiva
              and r.fechaInicio > :fechaActual
            """)
    long contarFuturasActivas(@Param("solicitanteBusqueda") String solicitanteBusqueda,
                              @Param("fechaActual") LocalDateTime fechaActual,
                              @Param("estadoActiva") String estadoActiva);
}
