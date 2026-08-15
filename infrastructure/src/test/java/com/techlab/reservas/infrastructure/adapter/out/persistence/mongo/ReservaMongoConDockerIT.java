package com.techlab.reservas.infrastructure.adapter.out.persistence.mongo;

import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.exception.LimiteReservasActivasException;
import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.in.FiltroReservasQuery;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import com.techlab.reservas.infrastructure.soporte.ConfiguracionDeTiempoDePrueba;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Verificación de la bonificación: el segundo adaptador contra un MongoDB real.
 *
 * <p>Etiquetada como {@code contenedores}, así que <b>no se ejecuta con {@code ./mvnw test}</b>.
 * Para lanzarla:</p>
 *
 * <pre>
 *   docker compose up -d mongo
 *   ./mvnw test -Dpruebas.excluidas= -Dgroups=contenedores
 * </pre>
 *
 * <p>La prueba es deliberadamente idéntica en espíritu a la de PostgreSQL: se ejercita el mismo
 * {@link ReservaUseCase}, con las mismas reglas y los mismos resultados esperados, sin que el
 * dominio ni la capa de aplicación sepan que debajo hay documentos en lugar de filas. Esa es
 * exactamente la propiedad que el examen pide demostrar.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("mongo")
@TestPropertySource(properties = "spring.data.mongodb.uri=${MONGO_URI:mongodb://localhost:27017/techlab_verificacion}")
@Import(ConfiguracionDeTiempoDePrueba.class)
@Tag("contenedores")
@DisplayName("MongoDB real (requiere Docker)")
class ReservaMongoConDockerIT {

    private static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime JUEVES_11_00 = LocalDateTime.of(2026, 9, 10, 11, 0);
    private static final LocalDateTime JUEVES_13_00 = LocalDateTime.of(2026, 9, 10, 13, 0);
    private static final BigDecimal TARIFA_50 = new BigDecimal("50.00");

    @Autowired
    private ReservaUseCase reservas;

    @Autowired
    private ReservaRepositoryPort repositorio;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void limpiarLaColeccion() {
        mongoTemplate.dropCollection(ReservaDocument.class);
    }

    @Test
    @DisplayName("El adaptador de MongoDB satisface el mismo puerto que el relacional")
    void elPuertoLoImplementaElAdaptadorDeMongo() {
        assertThat(repositorio).isInstanceOf(ReservaMongoAdapter.class);
    }

    @Test
    @DisplayName("Crea, calcula el costo y persiste el documento")
    void creaYPersiste() {
        ReservaResponse creada = reservas.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00, TARIFA_50));

        assertThat(creada.costoTotal()).isEqualByComparingTo("180.00");
        assertThat(creada.estado()).isEqualTo(EstadoReserva.ACTIVA);
        assertThat(reservas.obtenerPorId(creada.id()).costoTotal()).isEqualByComparingTo("180.00");
    }

    @Test
    @DisplayName("Regla 6 - detecta la superposición y la libera al cancelar")
    void detectaSuperposicionYLaLiberaAlCancelar() {
        ReservaResponse primera = reservas.crear(new CrearReservaCommand(
                "PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00, TARIFA_50));

        assertThatExceptionOfType(HorarioNoDisponibleException.class)
                .isThrownBy(() -> reservas.crear(new CrearReservaCommand(
                        "PROY-01", "Luis Rojas", JUEVES_11_00, JUEVES_13_00, TARIFA_50)));

        // Consecutivas: no se solapan.
        reservas.crear(new CrearReservaCommand(
                "PROY-02", "Luis Rojas", JUEVES_09_00, JUEVES_11_00, TARIFA_50));
        reservas.crear(new CrearReservaCommand(
                "PROY-02", "Luis Rojas", JUEVES_11_00, JUEVES_13_00, TARIFA_50));

        reservas.cancelar(primera.id());

        assertThat(reservas.crear(new CrearReservaCommand(
                "PROY-01", "Marta Díaz", JUEVES_09_00, JUEVES_13_00, TARIFA_50)).estado())
                .isEqualTo(EstadoReserva.ACTIVA);
    }

    @Test
    @DisplayName("Regla 16 y 18 - el cupo de tres reservas futuras no distingue mayúsculas")
    void aplicaElCupoSinDistinguirMayusculas() {
        reservas.crear(new CrearReservaCommand("PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00, TARIFA_50));
        reservas.crear(new CrearReservaCommand("PROY-02", "ANA TORRES", JUEVES_09_00, JUEVES_11_00, TARIFA_50));
        reservas.crear(new CrearReservaCommand("PROY-03", "  ana torres  ", JUEVES_09_00, JUEVES_11_00, TARIFA_50));

        assertThatExceptionOfType(LimiteReservasActivasException.class)
                .isThrownBy(() -> reservas.crear(new CrearReservaCommand(
                        "PROY-04", "Ana Torres", JUEVES_09_00, JUEVES_11_00, TARIFA_50)));
    }

    @Test
    @DisplayName("Los filtros del listado se comportan igual que en PostgreSQL")
    void losFiltrosSeComportanIgual() {
        ReservaResponse cancelable = reservas.crear(new CrearReservaCommand(
                "PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00, TARIFA_50));
        reservas.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Luis Rojas", JUEVES_11_00, JUEVES_13_00, TARIFA_50));
        reservas.cancelar(cancelable.id());

        assertThat(reservas.listar(FiltroReservasQuery.sinFiltros())).hasSize(2);
        assertThat(reservas.listar(new FiltroReservasQuery("proy-01", null))).hasSize(1);
        assertThat(reservas.listar(new FiltroReservasQuery(null, EstadoReserva.ACTIVA))).hasSize(1);
        assertThat(reservas.listar(new FiltroReservasQuery("PROY-01", EstadoReserva.CANCELADA))).hasSize(1);
    }
}
