package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.in.FiltroReservasQuery;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import com.techlab.reservas.infrastructure.soporte.ConfiguracionDeTiempoDePrueba;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Verificación contra un PostgreSQL real, no contra H2.
 *
 * <p>Está etiquetada como {@code contenedores} y <b>no se ejecuta con {@code ./mvnw test}</b>:
 * el resto de la batería debe poder correr sin Docker. Para lanzarla:</p>
 *
 * <pre>
 *   cp .env.example .env &amp;&amp; set -a &amp;&amp; . ./.env &amp;&amp; set +a
 *   docker compose up -d postgres
 *   ./mvnw test -Dpruebas.excluidas= -Dgroups=contenedores
 * </pre>
 *
 * <p>Lo que aquí se comprueba y H2 no puede garantizar: que la migración de Flyway se aplica
 * sobre PostgreSQL, que Hibernate valida el esquema resultante y que las consultas del adaptador
 * se ejecutan tal cual en el motor de producción. Las credenciales llegan por
 * {@code DB_URL}, {@code DB_USERNAME} y {@code DB_PASSWORD}, igual que en producción.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Import(ConfiguracionDeTiempoDePrueba.class)
@Transactional
@Tag("contenedores")
@DisplayName("PostgreSQL real (requiere Docker)")
class ReservaPostgresConDockerIT {

    private static final LocalDateTime JUEVES_09_00 = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime JUEVES_11_00 = LocalDateTime.of(2026, 9, 10, 11, 0);
    private static final LocalDateTime JUEVES_13_00 = LocalDateTime.of(2026, 9, 10, 13, 0);

    @Autowired
    private ReservaUseCase reservas;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * {@link JdbcTemplate} lee por debajo de la sesión de JPA, así que hay que volcar antes lo que
     * Hibernate tiene pendiente. Es una particularidad de esta prueba, no del adaptador.
     */
    private void volcarPendientes() {
        entityManager.flush();
    }

    @Test
    @DisplayName("Flyway dejó la tabla y los dos índices que espera el modelo")
    void elEsquemaDeProduccionEsElEsperado() {
        List<String> columnas = jdbc.queryForList(
                "select column_name from information_schema.columns where table_name = 'reservas'",
                String.class);
        List<String> indices = jdbc.queryForList(
                "select indexname from pg_indexes where tablename = 'reservas'", String.class);

        assertThat(columnas).contains("id", "codigo_equipo", "solicitante", "solicitante_busqueda",
                "fecha_inicio", "fecha_fin", "tarifa_por_hora", "costo_total", "estado", "fecha_creacion");
        assertThat(indices).contains("idx_reservas_codigo_equipo", "idx_reservas_solicitante_busqueda");
    }

    @Test
    @DisplayName("El caso de uso completo funciona sobre PostgreSQL")
    void elCasoDeUsoFuncionaSobrePostgres() {
        ReservaResponse creada = reservas.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Ana Torres", JUEVES_09_00, JUEVES_13_00, new BigDecimal("50.00")));

        assertThat(creada.costoTotal()).isEqualByComparingTo("180.00");
        assertThat(creada.estado()).isEqualTo(EstadoReserva.ACTIVA);

        // La fila existe de verdad, con el costo ya redondeado por el dominio.
        volcarPendientes();
        BigDecimal costoEnLaTabla = jdbc.queryForObject(
                "select costo_total from reservas where id = ?", BigDecimal.class, creada.id());
        assertThat(costoEnLaTabla).isEqualByComparingTo("180.00");

        // Regla 6 sobre el motor real.
        assertThatExceptionOfType(HorarioNoDisponibleException.class)
                .isThrownBy(() -> reservas.crear(new CrearReservaCommand(
                        "LAB-LAPTOP-01", "Luis Rojas", JUEVES_11_00, JUEVES_13_00, new BigDecimal("50.00"))));

        // Cancelar actualiza la fila y libera el horario.
        assertThat(reservas.cancelar(creada.id()).estado()).isEqualTo(EstadoReserva.CANCELADA);
        assertThat(reservas.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Luis Rojas", JUEVES_09_00, JUEVES_13_00, new BigDecimal("50.00"))).id())
                .isNotNull();
        volcarPendientes();
        assertThat(jdbc.queryForObject("select count(*) from reservas", Long.class)).isEqualTo(2L);
    }

    @Test
    @DisplayName("El conteo por solicitante usa la clave indexada y no distingue mayúsculas")
    void elConteoPorSolicitanteIgnoraMayusculas() {
        reservas.crear(new CrearReservaCommand(
                "PROY-01", "Ana Torres", JUEVES_09_00, JUEVES_11_00, new BigDecimal("50.00")));
        reservas.crear(new CrearReservaCommand(
                "PROY-02", "ANA TORRES", JUEVES_11_00, JUEVES_13_00, new BigDecimal("50.00")));

        volcarPendientes();
        List<String> claves = jdbc.queryForList(
                "select solicitante_busqueda from reservas order by solicitante_busqueda", String.class);

        assertThat(claves).containsExactly("ana torres", "ana torres");
        assertThat(reservas.listar(new FiltroReservasQuery(null, EstadoReserva.ACTIVA))).hasSize(2);
    }
}
