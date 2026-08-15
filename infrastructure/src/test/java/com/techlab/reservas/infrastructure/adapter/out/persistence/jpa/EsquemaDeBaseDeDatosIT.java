package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba que la migración de Flyway y el modelo de persistencia dicen lo mismo.
 *
 * <p>Aquí no se usa {@code create-drop}: el esquema lo crea la migración
 * {@code V1__crear_tabla_reservas.sql} —la misma que se ejecutará en PostgreSQL— y Hibernate
 * arranca en modo {@code validate}. Si alguien cambia un tipo, un nombre de columna o una
 * longitud en la entidad y se olvida de la migración, el contexto no levanta y esta prueba falla.
 * Es el fallo que, sin esta prueba, aparecería en producción.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:techlab_migraciones;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@Transactional
@DisplayName("Migración de base de datos")
class EsquemaDeBaseDeDatosIT {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);

    @Autowired
    private ReservaRepositoryPort repositorio;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("El esquema creado por Flyway valida contra la entidad JPA y admite escrituras")
    void elEsquemaMigradoSoportaElModelo() {
        Reserva reserva = Reserva.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Ana Torres",
                LocalDateTime.of(2026, 9, 10, 9, 0),
                LocalDateTime.of(2026, 9, 10, 13, 0),
                new BigDecimal("50.00")), AHORA);

        repositorio.guardar(reserva);

        assertThat(repositorio.buscarPorId(reserva.id()))
                .hasValueSatisfying(guardada -> assertThat(guardada.costoTotal()).isEqualByComparingTo("180.00"));
    }

    @Test
    @DisplayName("Existe el índice sobre codigo_equipo que exige el enunciado")
    void existeElIndiceSobreCodigoEquipo() {
        List<String> indices = jdbc.queryForList(
                "select index_name from information_schema.indexes where table_name = 'RESERVAS'",
                String.class);

        assertThat(indices).anyMatch(nombre -> nombre.equalsIgnoreCase("idx_reservas_codigo_equipo"));
    }
}
