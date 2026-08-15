package com.techlab.reservas.domain.model;

import com.techlab.reservas.domain.exception.CodigoError;
import com.techlab.reservas.domain.exception.ReservaInvalidaException;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.techlab.reservas.domain.DatosDePrueba.AHORA;
import static com.techlab.reservas.domain.DatosDePrueba.DOMINGO_09_00;
import static com.techlab.reservas.domain.DatosDePrueba.DOMINGO_11_00;
import static com.techlab.reservas.domain.DatosDePrueba.JUEVES_09_00;
import static com.techlab.reservas.domain.DatosDePrueba.JUEVES_13_00;
import static com.techlab.reservas.domain.DatosDePrueba.LIMITE_30_DIAS;
import static com.techlab.reservas.domain.DatosDePrueba.SABADO_09_00;
import static com.techlab.reservas.domain.DatosDePrueba.SABADO_11_00;
import static com.techlab.reservas.domain.DatosDePrueba.TARIFA_50;
import static com.techlab.reservas.domain.DatosDePrueba.comando;
import static com.techlab.reservas.domain.DatosDePrueba.comandoValido;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Reglas de creación que el modelo de dominio decide por sí solo.
 * Ni Spring, ni base de datos, ni HTTP: Java puro y un «ahora» inyectado.
 */
@DisplayName("Reserva: creación")
class ReservaCreacionTest {

    @Nested
    @DisplayName("Casos correctos")
    class CasosCorrectos {

        @Test
        @DisplayName("Prueba 1 - crea una reserva normal y calcula su costo (4 h x 50.00 = 200.00)")
        void creaReservaNormal() {
            Reserva reserva = Reserva.crear(comandoValido(), AHORA);

            assertThat(reserva.codigoEquipo()).isEqualTo("PROY-01");
            assertThat(reserva.solicitante()).isEqualTo("Ana Torres");
            assertThat(reserva.fechaInicio()).isEqualTo(JUEVES_09_00);
            assertThat(reserva.fechaFin()).isEqualTo(JUEVES_13_00);
            assertThat(reserva.tarifaPorHora()).isEqualByComparingTo("50.00");
            assertThat(reserva.costoTotal()).isEqualByComparingTo("200.00");
        }

        @Test
        @DisplayName("Reglas 19 y 20 - nace ACTIVA, con identificador y fecha de creación automáticos")
        void naceActivaConIdentificadorYFecha() {
            Reserva reserva = Reserva.crear(comandoValido(), AHORA);

            assertThat(reserva.estado()).isEqualTo(EstadoReserva.ACTIVA);
            assertThat(reserva.id()).isNotNull();
            assertThat(reserva.fechaCreacion()).isEqualTo(AHORA);
        }

        @Test
        @DisplayName("Prueba 2 - aplica el descuento del 10 % a los equipos LAB- (4 h x 50.00 -> 180.00)")
        void aplicaDescuentoDeLaboratorio() {
            Reserva reserva = Reserva.crear(
                    comando("LAB-LAPTOP-01", JUEVES_09_00, JUEVES_13_00), AHORA);

            assertThat(reserva.costoTotal()).isEqualByComparingTo("180.00");
        }

        @Test
        @DisplayName("Prueba 15 - combina el recargo de sábado y el descuento LAB- (2 h x 50.00 -> 108.00)")
        void combinaRecargoDeSabadoYDescuento() {
            Reserva reserva = Reserva.crear(
                    comando("LAB-CAMARA-02", SABADO_09_00, SABADO_11_00), AHORA);

            assertThat(reserva.costoTotal()).isEqualByComparingTo("108.00");
        }

        @Test
        @DisplayName("Reglas 17 y 18 - normaliza el código a mayúsculas y recorta los espacios")
        void normalizaCodigoYSolicitante() {
            CrearReservaCommand comando = new CrearReservaCommand(
                    "  lab-laptop-01  ", "  Ana Torres  ", JUEVES_09_00, JUEVES_13_00, TARIFA_50);

            Reserva reserva = Reserva.crear(comando, AHORA);

            assertThat(reserva.codigoEquipo()).isEqualTo("LAB-LAPTOP-01");
            assertThat(reserva.solicitante()).isEqualTo("Ana Torres");
            // El descuento se aplica sobre el código ya normalizado.
            assertThat(reserva.costoTotal()).isEqualByComparingTo("180.00");
        }

        @Test
        @DisplayName("Regla 4 - acepta la duración mínima de una hora")
        void aceptaDuracionMinima() {
            Reserva reserva = Reserva.crear(
                    comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusHours(1)), AHORA);

            assertThat(reserva.costoTotal()).isEqualByComparingTo("50.00");
        }

        @Test
        @DisplayName("Regla 4 - acepta la duración máxima de ocho horas")
        void aceptaDuracionMaxima() {
            Reserva reserva = Reserva.crear(
                    comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusHours(8)), AHORA);

            assertThat(reserva.costoTotal()).isEqualByComparingTo("400.00");
        }

        @Test
        @DisplayName("Regla 14 - acepta una reserva que termina justo a la hora de cierre")
        void aceptaReservaQueTerminaAlCierre() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 19, 0);

            Reserva reserva = Reserva.crear(comando("PROY-01", inicio, inicio.plusHours(1)), AHORA);

            assertThat(reserva.fechaFin().toLocalTime()).isEqualTo(PoliticaReservas.HORA_CIERRE);
        }

        @Test
        @DisplayName("Regla 15 - acepta los minutos 30")
        void aceptaMediasHoras() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 9, 30);

            Reserva reserva = Reserva.crear(comando("PROY-01", inicio, inicio.plusHours(1)), AHORA);

            assertThat(reserva.fechaInicio().getMinute()).isEqualTo(30);
        }

        @Test
        @DisplayName("Regla 12 - acepta el día 30 exacto de anticipación")
        void aceptaElLimiteDeTreintaDias() {
            Reserva reserva = Reserva.crear(
                    comando("PROY-01", LIMITE_30_DIAS, LIMITE_30_DIAS.plusHours(1)), AHORA);

            assertThat(reserva.fechaInicio()).isEqualTo(LIMITE_30_DIAS);
        }

        @Test
        @DisplayName("Regla 11 - acepta exactamente dos horas de anticipación")
        void aceptaLaAnticipacionMinimaExacta() {
            LocalDateTime inicio = AHORA.plusHours(2);

            Reserva reserva = Reserva.crear(comando("PROY-01", inicio, inicio.plusHours(1)), AHORA);

            assertThat(reserva.fechaInicio()).isEqualTo(inicio);
        }
    }

    @Nested
    @DisplayName("Casos rechazados")
    class CasosRechazados {

        @ParameterizedTest(name = "código \"{0}\"")
        @ValueSource(strings = {"", "   "})
        @DisplayName("Regla 1 - rechaza el código del equipo vacío")
        void rechazaCodigoVacio(String codigo) {
            assertRechaza(comando(codigo, JUEVES_09_00, JUEVES_13_00),
                    CodigoError.CODIGO_EQUIPO_REQUERIDO);
        }

        @Test
        @DisplayName("Regla 1 - rechaza el código del equipo nulo")
        void rechazaCodigoNulo() {
            assertRechaza(comando(null, JUEVES_09_00, JUEVES_13_00),
                    CodigoError.CODIGO_EQUIPO_REQUERIDO);
        }

        @ParameterizedTest(name = "solicitante \"{0}\"")
        @ValueSource(strings = {"", "   "})
        @DisplayName("Regla 2 - rechaza el nombre del solicitante vacío")
        void rechazaSolicitanteVacio(String solicitante) {
            CrearReservaCommand comando =
                    new CrearReservaCommand("PROY-01", solicitante, JUEVES_09_00, JUEVES_13_00, TARIFA_50);

            assertRechaza(comando, CodigoError.SOLICITANTE_REQUERIDO);
        }

        @Test
        @DisplayName("Regla 3 - rechaza la fecha de fin anterior o igual a la de inicio")
        void rechazaOrdenDeFechasInvalido() {
            assertRechaza(comando("PROY-01", JUEVES_13_00, JUEVES_09_00),
                    CodigoError.ORDEN_FECHAS_INVALIDO);
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_09_00),
                    CodigoError.ORDEN_FECHAS_INVALIDO);
        }

        @Test
        @DisplayName("Prueba 4 - rechaza una duración mayor a ocho horas")
        void rechazaDuracionExcesiva() {
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusHours(9)),
                    CodigoError.DURACION_INVALIDA);
        }

        @Test
        @DisplayName("Regla 4 - rechaza una duración menor a una hora")
        void rechazaDuracionInsuficiente() {
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusMinutes(30)),
                    CodigoError.DURACION_INVALIDA);
        }

        @ParameterizedTest(name = "tarifa {0}")
        @ValueSource(strings = {"0", "0.00", "-1", "-50.00", "0.004"})
        @DisplayName("Prueba 3 - rechaza una tarifa igual o menor que cero")
        void rechazaTarifaNoPositiva(String tarifa) {
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_13_00, new BigDecimal(tarifa)),
                    CodigoError.TARIFA_INVALIDA);
        }

        @Test
        @DisplayName("Prueba 11 - rechaza una reserva en domingo")
        void rechazaDomingo() {
            assertRechaza(comando("PROY-01", DOMINGO_09_00, DOMINGO_11_00),
                    CodigoError.DIA_NO_LABORABLE);
        }

        @Test
        @DisplayName("Prueba 11 - rechaza una reserva que empieza antes de las 08:00")
        void rechazaInicioAntesDeLaApertura() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 7, 0);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(2)),
                    CodigoError.HORARIO_FUERA_DE_ATENCION);
        }

        @Test
        @DisplayName("Prueba 11 - rechaza una reserva que termina después de las 20:00")
        void rechazaFinDespuesDelCierre() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 19, 30);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(1)),
                    CodigoError.HORARIO_FUERA_DE_ATENCION);
        }

        @Test
        @DisplayName("Regla 14 - rechaza una reserva que se extiende al día siguiente")
        void rechazaReservaQueCruzaElDia() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 19, 0);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(6)),
                    CodigoError.HORARIO_FUERA_DE_ATENCION);
        }

        @Test
        @DisplayName("Prueba 12 - rechaza minutos que no respetan los bloques de 30 minutos")
        void rechazaMinutosInvalidos() {
            LocalDateTime inicio = LocalDateTime.of(2026, 9, 10, 9, 15);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(1)),
                    CodigoError.INTERVALO_INVALIDO);
        }

        @Test
        @DisplayName("Prueba 12 - rechaza una hora de fin fuera de bloque aunque el inicio sea válido")
        void rechazaFinFueraDeBloque() {
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_09_00.plusMinutes(75)),
                    CodigoError.INTERVALO_INVALIDO);
        }

        @Test
        @DisplayName("Regla 11 - rechaza menos de dos horas de anticipación")
        void rechazaAnticipacionInsuficiente() {
            LocalDateTime inicio = AHORA.plusHours(1);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(1)),
                    CodigoError.ANTICIPACION_INSUFICIENTE);
        }

        @Test
        @DisplayName("Prueba 13 - rechaza más de 30 días de anticipación")
        void rechazaAnticipacionExcesiva() {
            LocalDateTime inicio = LIMITE_30_DIAS.plusDays(1);

            assertRechaza(comando("PROY-01", inicio, inicio.plusHours(1)),
                    CodigoError.ANTICIPACION_EXCESIVA);
        }

        @Test
        @DisplayName("Regla 3 - rechaza fechas nulas")
        void rechazaFechasNulas() {
            assertRechaza(comando("PROY-01", null, JUEVES_13_00), CodigoError.FECHAS_REQUERIDAS);
            assertRechaza(comando("PROY-01", JUEVES_09_00, null), CodigoError.FECHAS_REQUERIDAS);
        }

        @Test
        @DisplayName("Regla 5 - rechaza una tarifa nula")
        void rechazaTarifaNula() {
            assertRechaza(comando("PROY-01", JUEVES_09_00, JUEVES_13_00, null),
                    CodigoError.TARIFA_INVALIDA);
        }
    }

    private static void assertRechaza(CrearReservaCommand comando, CodigoError codigoEsperado) {
        assertThatExceptionOfType(ReservaInvalidaException.class)
                .isThrownBy(() -> Reserva.crear(comando, AHORA))
                .satisfies(excepcion -> assertThat(excepcion.codigo()).isEqualTo(codigoEsperado));
    }
}
