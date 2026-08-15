package com.techlab.reservas.domain.model;

import com.techlab.reservas.domain.exception.CancelacionFueraDePlazoException;
import com.techlab.reservas.domain.exception.CodigoError;
import com.techlab.reservas.domain.exception.ReservaYaCanceladaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static com.techlab.reservas.domain.DatosDePrueba.AHORA;
import static com.techlab.reservas.domain.DatosDePrueba.JUEVES_09_00;
import static com.techlab.reservas.domain.DatosDePrueba.JUEVES_13_00;
import static com.techlab.reservas.domain.DatosDePrueba.comandoValido;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Reglas de cancelación. La transición de estado y el plazo son decisiones del modelo,
 * no de la entidad JPA ni del controlador.
 */
@DisplayName("Reserva: cancelación")
class ReservaCancelacionTest {

    private static final LocalDateTime DOS_HORAS_ANTES = JUEVES_09_00.minusHours(2);
    private static final LocalDateTime UNA_HORA_ANTES = JUEVES_09_00.minusHours(1);

    @Test
    @DisplayName("Prueba 7 - cancela una reserva activa y conserva el costo original")
    void cancelaReservaActiva() {
        Reserva reserva = Reserva.crear(comandoValido(), AHORA);

        Reserva cancelada = reserva.cancelar(AHORA);

        assertThat(cancelada.estado()).isEqualTo(EstadoReserva.CANCELADA);
        assertThat(cancelada.costoTotal()).isEqualByComparingTo(reserva.costoTotal());
        assertThat(cancelada.id()).isEqualTo(reserva.id());
        assertThat(cancelada.fechaCreacion()).isEqualTo(reserva.fechaCreacion());
        assertThat(cancelada.fechaInicio()).isEqualTo(JUEVES_09_00);
        assertThat(cancelada.fechaFin()).isEqualTo(JUEVES_13_00);
    }

    @Test
    @DisplayName("Regla de cancelación 4 - la reserva original permanece intacta (el modelo es inmutable)")
    void noMutaLaReservaOriginal() {
        Reserva reserva = Reserva.crear(comandoValido(), AHORA);

        reserva.cancelar(AHORA);

        assertThat(reserva.estado()).isEqualTo(EstadoReserva.ACTIVA);
    }

    @Test
    @DisplayName("Regla de cancelación 3 - acepta la cancelación exactamente dos horas antes")
    void aceptaElLimiteExactoDeDosHoras() {
        Reserva reserva = Reserva.crear(comandoValido(), AHORA);

        Reserva cancelada = reserva.cancelar(DOS_HORAS_ANTES);

        assertThat(cancelada.estado()).isEqualTo(EstadoReserva.CANCELADA);
    }

    @Test
    @DisplayName("Prueba 8 - rechaza la cancelación con menos de dos horas de anticipación")
    void rechazaCancelacionTardia() {
        Reserva reserva = Reserva.crear(comandoValido(), AHORA);

        assertThatExceptionOfType(CancelacionFueraDePlazoException.class)
                .isThrownBy(() -> reserva.cancelar(UNA_HORA_ANTES))
                .satisfies(excepcion -> assertThat(excepcion.codigo())
                        .isEqualTo(CodigoError.CANCELACION_FUERA_DE_PLAZO));
    }

    @Test
    @DisplayName("Prueba 9 - rechaza cancelar dos veces la misma reserva")
    void rechazaSegundaCancelacion() {
        Reserva cancelada = Reserva.crear(comandoValido(), AHORA).cancelar(AHORA);

        assertThatExceptionOfType(ReservaYaCanceladaException.class)
                .isThrownBy(() -> cancelada.cancelar(AHORA))
                .satisfies(excepcion -> assertThat(excepcion.codigo())
                        .isEqualTo(CodigoError.RESERVA_YA_CANCELADA));
    }

    @Test
    @DisplayName("Regla 6 - una reserva cancelada deja de bloquear el horario")
    void laReservaCanceladaLiberaElHorario() {
        Reserva reserva = Reserva.crear(comandoValido(), AHORA);

        assertThat(reserva.bloqueaHorario()).isTrue();
        assertThat(reserva.cancelar(AHORA).bloqueaHorario()).isFalse();
    }

    @Test
    @DisplayName("EstadoReserva - solo admite la transición ACTIVA -> CANCELADA")
    void soloAdmiteLaTransicionValida() {
        assertThat(EstadoReserva.ACTIVA.permiteTransicionA(EstadoReserva.CANCELADA)).isTrue();
        assertThat(EstadoReserva.ACTIVA.permiteTransicionA(EstadoReserva.ACTIVA)).isFalse();
        assertThat(EstadoReserva.CANCELADA.permiteTransicionA(EstadoReserva.ACTIVA)).isFalse();
        assertThat(EstadoReserva.CANCELADA.permiteTransicionA(EstadoReserva.CANCELADA)).isFalse();
    }
}
