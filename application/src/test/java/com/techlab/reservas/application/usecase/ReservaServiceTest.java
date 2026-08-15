package com.techlab.reservas.application.usecase;

import com.techlab.reservas.application.doble.RepositorioReservasEnMemoria;
import com.techlab.reservas.application.doble.TiempoFijo;
import com.techlab.reservas.domain.exception.CancelacionFueraDePlazoException;
import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.exception.LimiteReservasActivasException;
import com.techlab.reservas.domain.exception.ReservaInvalidaException;
import com.techlab.reservas.domain.exception.ReservaNoEncontradaException;
import com.techlab.reservas.domain.exception.ReservaYaCanceladaException;
import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.in.FiltroReservasQuery;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Casos de uso probados de punta a punta contra dobles en memoria.
 *
 * <p>No hay contexto de Spring, ni base de datos, ni HTTP: exactamente lo que pide el enunciado
 * cuando dice que las reglas de negocio deben poder probarse sin levantar el contexto.</p>
 */
@DisplayName("ReservaService: casos de uso")
class ReservaServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);
    private static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime JUEVES_11_00 = LocalDateTime.of(2026, 9, 10, 11, 0);
    private static final LocalDateTime JUEVES_13_00 = LocalDateTime.of(2026, 9, 10, 13, 0);
    private static final BigDecimal TARIFA_50 = new BigDecimal("50.00");

    private RepositorioReservasEnMemoria repositorio;
    private TiempoFijo tiempo;
    private ReservaUseCase reservas;

    @BeforeEach
    void prepararEscenario() {
        repositorio = new RepositorioReservasEnMemoria();
        tiempo = new TiempoFijo(AHORA);
        reservas = new ReservaService(repositorio, tiempo);
    }

    @Nested
    @DisplayName("Crear")
    class Crear {

        @Test
        @DisplayName("Prueba 1 - guarda la reserva y devuelve sus datos calculados")
        void creaYPersisteLaReserva() {
            ReservaResponse creada = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            assertThat(creada.id()).isNotNull();
            assertThat(creada.estado()).isEqualTo(EstadoReserva.ACTIVA);
            assertThat(creada.costoTotal()).isEqualByComparingTo("200.00");
            assertThat(creada.fechaCreacion()).isEqualTo(AHORA);
            assertThat(repositorio.cantidadAlmacenada()).isEqualTo(1);
        }

        @Test
        @DisplayName("Prueba 2 - el descuento LAB- llega hasta la respuesta del caso de uso")
        void aplicaElDescuentoDeLaboratorio() {
            ReservaResponse creada = reservas.crear(comando("LAB-LAPTOP-01", JUEVES_09_00, JUEVES_13_00));

            assertThat(creada.costoTotal()).isEqualByComparingTo("180.00");
        }

        @Test
        @DisplayName("Prueba 5 - rechaza un horario superpuesto para el mismo equipo")
        void rechazaHorarioSuperpuesto() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            assertThatExceptionOfType(HorarioNoDisponibleException.class)
                    .isThrownBy(() -> reservas.crear(comando("PROY-01", JUEVES_11_00, JUEVES_13_00)));

            assertThat(repositorio.cantidadAlmacenada()).isEqualTo(1);
        }

        @Test
        @DisplayName("Regla 6 - dos reservas consecutivas del mismo equipo no se consideran superpuestas")
        void permiteReservasConsecutivas() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_11_00));

            ReservaResponse segunda = reservas.crear(comando("PROY-01", JUEVES_11_00, JUEVES_13_00));

            assertThat(segunda.id()).isNotNull();
            assertThat(repositorio.cantidadAlmacenada()).isEqualTo(2);
        }

        @Test
        @DisplayName("Regla 6 - el mismo horario en otro equipo sí se permite")
        void permiteElMismoHorarioEnOtroEquipo() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            ReservaResponse otra = reservas.crear(comando("PROY-02", JUEVES_09_00, JUEVES_13_00));

            assertThat(otra.codigoEquipo()).isEqualTo("PROY-02");
        }

        @Test
        @DisplayName("Regla 17 - el equipo se busca por su código normalizado")
        void detectaSuperposicionAunConCodigoSinNormalizar() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            assertThatExceptionOfType(HorarioNoDisponibleException.class)
                    .isThrownBy(() -> reservas.crear(comando("  proy-01  ", JUEVES_09_00, JUEVES_13_00)));
        }

        @Test
        @DisplayName("Prueba 14 - rechaza la cuarta reserva futura activa del mismo solicitante")
        void rechazaLaCuartaReservaFutura() {
            crearParaSolicitante("Ana Torres", "PROY-01");
            crearParaSolicitante("Ana Torres", "PROY-02");
            crearParaSolicitante("Ana Torres", "PROY-03");

            assertThatExceptionOfType(LimiteReservasActivasException.class)
                    .isThrownBy(() -> crearParaSolicitante("Ana Torres", "PROY-04"));

            assertThat(repositorio.cantidadAlmacenada()).isEqualTo(3);
        }

        @Test
        @DisplayName("Regla 18 - el cupo del solicitante no distingue mayúsculas de minúsculas")
        void elCupoIgnoraMayusculas() {
            crearParaSolicitante("Ana Torres", "PROY-01");
            crearParaSolicitante("ANA TORRES", "PROY-02");
            crearParaSolicitante("ana torres", "PROY-03");

            assertThatExceptionOfType(LimiteReservasActivasException.class)
                    .isThrownBy(() -> crearParaSolicitante("  ana TORRES  ", "PROY-04"));
        }

        @Test
        @DisplayName("Regla 16 - una reserva cancelada libera el cupo del solicitante")
        void laReservaCanceladaLiberaElCupo() {
            ReservaResponse primera = crearParaSolicitante("Ana Torres", "PROY-01");
            crearParaSolicitante("Ana Torres", "PROY-02");
            crearParaSolicitante("Ana Torres", "PROY-03");

            reservas.cancelar(primera.id());

            assertThat(crearParaSolicitante("Ana Torres", "PROY-04").id()).isNotNull();
        }

        @Test
        @DisplayName("Prueba 16 - una reserva cancelada deja libre el horario del equipo")
        void laReservaCanceladaLiberaElHorario() {
            ReservaResponse primera = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));
            reservas.cancelar(primera.id());

            ReservaResponse segunda = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            assertThat(segunda.id()).isNotEqualTo(primera.id());
            assertThat(segunda.estado()).isEqualTo(EstadoReserva.ACTIVA);
        }

        @Test
        @DisplayName("Las reglas del dominio se aplican antes de tocar el repositorio")
        void noGuardaNadaSiElDominioRechazaLosDatos() {
            assertThatExceptionOfType(ReservaInvalidaException.class)
                    .isThrownBy(() -> reservas.crear(
                            comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusHours(9))));

            assertThat(repositorio.cantidadAlmacenada()).isZero();
        }
    }

    @Nested
    @DisplayName("Consultar y listar")
    class ConsultarYListar {

        @Test
        @DisplayName("Devuelve una reserva existente por su identificador")
        void devuelveLaReservaPorId() {
            ReservaResponse creada = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            assertThat(reservas.obtenerPorId(creada.id()).id()).isEqualTo(creada.id());
        }

        @Test
        @DisplayName("Prueba 6 - falla al consultar una reserva inexistente")
        void fallaConReservaInexistente() {
            UUID inexistente = UUID.fromString("00000000-0000-0000-0000-000000000000");

            assertThatExceptionOfType(ReservaNoEncontradaException.class)
                    .isThrownBy(() -> reservas.obtenerPorId(inexistente));
        }

        @Test
        @DisplayName("Lista todas las reservas cuando no se indican filtros")
        void listaSinFiltros() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_11_00));
            reservas.crear(comando("PROY-02", JUEVES_11_00, JUEVES_13_00));

            List<ReservaResponse> resultado = reservas.listar(FiltroReservasQuery.sinFiltros());

            assertThat(resultado).hasSize(2);
        }

        @Test
        @DisplayName("Filtra por código de equipo, normalizando el valor recibido")
        void filtraPorCodigoDeEquipo() {
            reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_11_00));
            reservas.crear(comando("PROY-02", JUEVES_11_00, JUEVES_13_00));

            List<ReservaResponse> resultado =
                    reservas.listar(new FiltroReservasQuery(" proy-01 ", null));

            assertThat(resultado).singleElement()
                    .extracting(ReservaResponse::codigoEquipo).isEqualTo("PROY-01");
        }

        @Test
        @DisplayName("Filtra por estado y combina ambos filtros")
        void filtraPorEstadoYCombinaFiltros() {
            ReservaResponse primera = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_11_00));
            reservas.crear(comando("PROY-01", JUEVES_11_00, JUEVES_13_00));
            reservas.cancelar(primera.id());

            assertThat(reservas.listar(new FiltroReservasQuery(null, EstadoReserva.CANCELADA)))
                    .singleElement()
                    .extracting(ReservaResponse::id).isEqualTo(primera.id());
            assertThat(reservas.listar(new FiltroReservasQuery("PROY-01", EstadoReserva.ACTIVA)))
                    .hasSize(1);
        }
    }

    @Nested
    @DisplayName("Cancelar")
    class Cancelar {

        @Test
        @DisplayName("Prueba 7 - cancela sin borrar y sin alterar el costo")
        void cancelaLaReserva() {
            ReservaResponse creada = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));

            ReservaResponse cancelada = reservas.cancelar(creada.id());

            assertThat(cancelada.estado()).isEqualTo(EstadoReserva.CANCELADA);
            assertThat(cancelada.costoTotal()).isEqualByComparingTo(creada.costoTotal());
            assertThat(repositorio.cantidadAlmacenada()).isEqualTo(1);
            assertThat(reservas.obtenerPorId(creada.id()).estado()).isEqualTo(EstadoReserva.CANCELADA);
        }

        @Test
        @DisplayName("Prueba 8 - rechaza la cancelación con menos de dos horas de anticipación")
        void rechazaLaCancelacionTardia() {
            ReservaResponse creada = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));
            tiempo.mover(JUEVES_09_00.minusMinutes(90));

            assertThatExceptionOfType(CancelacionFueraDePlazoException.class)
                    .isThrownBy(() -> reservas.cancelar(creada.id()));

            assertThat(reservas.obtenerPorId(creada.id()).estado()).isEqualTo(EstadoReserva.ACTIVA);
        }

        @Test
        @DisplayName("Prueba 9 - rechaza la segunda cancelación de la misma reserva")
        void rechazaLaSegundaCancelacion() {
            ReservaResponse creada = reservas.crear(comando("PROY-01", JUEVES_09_00, JUEVES_13_00));
            reservas.cancelar(creada.id());

            assertThatExceptionOfType(ReservaYaCanceladaException.class)
                    .isThrownBy(() -> reservas.cancelar(creada.id()));
        }

        @Test
        @DisplayName("Regla de cancelación 1 - falla al cancelar una reserva inexistente")
        void fallaAlCancelarUnaReservaInexistente() {
            assertThatExceptionOfType(ReservaNoEncontradaException.class)
                    .isThrownBy(() -> reservas.cancelar(UUID.randomUUID()));
        }
    }

    // ------------------------------------------------------------------

    private static CrearReservaCommand comando(String codigoEquipo,
                                               LocalDateTime inicio,
                                               LocalDateTime fin) {
        return new CrearReservaCommand(codigoEquipo, "Ana Torres", inicio, fin, TARIFA_50);
    }

    private ReservaResponse crearParaSolicitante(String solicitante, String codigoEquipo) {
        return reservas.crear(new CrearReservaCommand(
                codigoEquipo, solicitante, JUEVES_09_00, JUEVES_13_00, TARIFA_50));
    }
}
