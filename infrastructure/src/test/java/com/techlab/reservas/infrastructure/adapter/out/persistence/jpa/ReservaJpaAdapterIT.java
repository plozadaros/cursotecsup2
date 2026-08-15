package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrato del puerto de salida verificado contra una base de datos real (H2 en modo PostgreSQL).
 *
 * <p>Aquí se comprueba lo que las pruebas con dobles no pueden garantizar: que las consultas SQL
 * implementen exactamente la misma semántica de solapamiento y de conteo que el resto del sistema.</p>
 */
@DataJpaTest
@Import({ReservaJpaAdapter.class, ReservaEntityMapper.class})
@ActiveProfiles("test")
@DisplayName("Adaptador de persistencia JPA")
class ReservaJpaAdapterIT {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);
    private static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime JUEVES_11_00 = LocalDateTime.of(2026, 9, 10, 11, 0);
    private static final LocalDateTime JUEVES_13_00 = LocalDateTime.of(2026, 9, 10, 13, 0);

    @Autowired
    private ReservaRepositoryPort repositorio;

    @Test
    @DisplayName("Guarda y recupera una reserva sin perder ningún dato")
    void guardaYRecupera() {
        Reserva reserva = reserva("LAB-LAPTOP-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00);

        repositorio.guardar(reserva);

        assertThat(repositorio.buscarPorId(reserva.id())).hasValueSatisfying(recuperada -> {
            assertThat(recuperada.id()).isEqualTo(reserva.id());
            assertThat(recuperada.codigoEquipo()).isEqualTo("LAB-LAPTOP-01");
            assertThat(recuperada.solicitante()).isEqualTo("Ana Torres");
            assertThat(recuperada.fechaInicio()).isEqualTo(JUEVES_09_00);
            assertThat(recuperada.fechaFin()).isEqualTo(JUEVES_13_00);
            assertThat(recuperada.tarifaPorHora()).isEqualByComparingTo("50.00");
            assertThat(recuperada.costoTotal()).isEqualByComparingTo("180.00");
            assertThat(recuperada.estado()).isEqualTo(EstadoReserva.ACTIVA);
            assertThat(recuperada.fechaCreacion()).isEqualTo(AHORA);
        });
    }

    @Test
    @DisplayName("Devuelve vacío cuando el identificador no existe")
    void devuelveVacioSiNoExiste() {
        assertThat(repositorio.buscarPorId(UUID.randomUUID())).isEmpty();
    }

    @Test
    @DisplayName("Detecta el solapamiento de horarios del mismo equipo")
    void detectaSolapamiento() {
        repositorio.guardar(reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00));

        assertThat(repositorio.existeSuperposicion("PROY-01", JUEVES_11_00, JUEVES_13_00)).isTrue();
        assertThat(repositorio.existeSuperposicion("PROY-01", JUEVES_09_00, JUEVES_11_00)).isTrue();
        // Otro equipo en el mismo horario no compite.
        assertThat(repositorio.existeSuperposicion("PROY-02", JUEVES_09_00, JUEVES_13_00)).isFalse();
    }

    @Test
    @DisplayName("Dos reservas consecutivas no se consideran superpuestas")
    void noConsideraSuperpuestasLasReservasConsecutivas() {
        repositorio.guardar(reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00));

        assertThat(repositorio.existeSuperposicion("PROY-01", JUEVES_11_00, JUEVES_13_00)).isFalse();
    }

    @Test
    @DisplayName("Prueba 16 - una reserva cancelada deja de bloquear el horario")
    void laReservaCanceladaNoBloquea() {
        Reserva reserva = reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00);
        repositorio.guardar(reserva);
        assertThat(repositorio.existeSuperposicion("PROY-01", JUEVES_09_00, JUEVES_13_00)).isTrue();

        repositorio.guardar(reserva.cancelar(AHORA));

        assertThat(repositorio.existeSuperposicion("PROY-01", JUEVES_09_00, JUEVES_13_00)).isFalse();
    }

    @Test
    @DisplayName("Cuenta las reservas futuras activas sin distinguir mayúsculas")
    void cuentaReservasFuturasActivas() {
        repositorio.guardar(reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00));
        repositorio.guardar(reserva("PROY-02", "ANA TORRES", JUEVES_11_00, JUEVES_13_00));
        repositorio.guardar(reserva("PROY-03", "Luis Rojas", JUEVES_09_00, JUEVES_11_00));

        assertThat(repositorio.contarReservasFuturasActivas("ana torres", AHORA)).isEqualTo(2);
        assertThat(repositorio.contarReservasFuturasActivas("Luis Rojas", AHORA)).isEqualTo(1);
        assertThat(repositorio.contarReservasFuturasActivas("Nadie", AHORA)).isZero();
    }

    @Test
    @DisplayName("No cuenta las reservas ya comenzadas ni las canceladas")
    void ignoraPasadasYCanceladas() {
        Reserva futura = reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00);
        repositorio.guardar(futura);
        repositorio.guardar(futura.cancelar(AHORA));

        assertThat(repositorio.contarReservasFuturasActivas("Ana Torres", AHORA)).isZero();
        // Después del inicio, la reserva deja de ser "futura".
        repositorio.guardar(reserva("PROY-02", "Ana Torres", JUEVES_09_00, JUEVES_11_00));
        assertThat(repositorio.contarReservasFuturasActivas("Ana Torres", JUEVES_13_00)).isZero();
    }

    @Test
    @DisplayName("Aplica los filtros de código de equipo y estado, sueltos o combinados")
    void aplicaLosFiltros() {
        Reserva cancelable = reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00);
        repositorio.guardar(cancelable);
        repositorio.guardar(reserva("LAB-LAPTOP-01", "Luis Rojas", JUEVES_11_00, JUEVES_13_00));
        repositorio.guardar(cancelable.cancelar(AHORA));

        assertThat(repositorio.buscar(null, null)).hasSize(2);
        assertThat(repositorio.buscar("PROY-01", null)).hasSize(1);
        assertThat(repositorio.buscar(null, EstadoReserva.ACTIVA)).hasSize(1);
        assertThat(repositorio.buscar("PROY-01", EstadoReserva.CANCELADA)).hasSize(1);
        assertThat(repositorio.buscar("PROY-01", EstadoReserva.ACTIVA)).isEmpty();
    }

    @Test
    @DisplayName("Cancelar actualiza la fila existente en lugar de crear una nueva")
    void cancelarNoDuplicaFilas() {
        Reserva reserva = reserva("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00);
        repositorio.guardar(reserva);

        repositorio.guardar(reserva.cancelar(AHORA));

        assertThat(repositorio.buscar(null, null)).hasSize(1);
        assertThat(repositorio.buscarPorId(reserva.id()))
                .hasValueSatisfying(actual -> assertThat(actual.estado()).isEqualTo(EstadoReserva.CANCELADA));
    }

    private static Reserva reserva(String codigoEquipo,
                                   String solicitante,
                                   LocalDateTime inicio,
                                   LocalDateTime fin) {
        return Reserva.crear(new CrearReservaCommand(
                codigoEquipo, solicitante, inicio, fin, new BigDecimal("50.00")), AHORA);
    }
}
