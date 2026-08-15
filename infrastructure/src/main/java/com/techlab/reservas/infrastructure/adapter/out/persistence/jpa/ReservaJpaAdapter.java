package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.NormalizadorTexto;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adaptador de salida sobre PostgreSQL (H2 en pruebas).
 *
 * <p>Implementa el puerto del dominio traduciendo cada operación a Spring Data. Es el único punto
 * del sistema donde conviven el lenguaje del negocio y el de la base de datos.</p>
 */
@Repository
@Profile("!mongo")
@Transactional(readOnly = true)
public class ReservaJpaAdapter implements ReservaRepositoryPort {

    private final ReservaJpaRepository repositorio;
    private final ReservaEntityMapper mapeador;

    public ReservaJpaAdapter(ReservaJpaRepository repositorio, ReservaEntityMapper mapeador) {
        this.repositorio = repositorio;
        this.mapeador = mapeador;
    }

    @Override
    @Transactional
    public Reserva guardar(Reserva reserva) {
        ReservaEntity guardada = repositorio.save(mapeador.aEntidad(reserva));
        return mapeador.aDominio(guardada);
    }

    @Override
    public Optional<Reserva> buscarPorId(UUID id) {
        return repositorio.findById(id).map(mapeador::aDominio);
    }

    @Override
    public List<Reserva> buscar(String codigoEquipo, EstadoReserva estado) {
        return repositorio.buscarPorFiltros(codigoEquipo, estado == null ? null : estado.name())
                .stream()
                .map(mapeador::aDominio)
                .toList();
    }

    @Override
    public boolean existeSuperposicion(String codigoEquipo, LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return repositorio.contarSuperpuestas(
                codigoEquipo, fechaInicio, fechaFin, EstadoReserva.ACTIVA.name()) > 0;
    }

    @Override
    public long contarReservasFuturasActivas(String solicitante, LocalDateTime fechaActual) {
        return repositorio.contarFuturasActivas(
                NormalizadorTexto.claveDeBusquedaSolicitante(solicitante),
                fechaActual,
                EstadoReserva.ACTIVA.name());
    }
}
