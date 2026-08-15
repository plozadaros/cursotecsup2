package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * El mapeador es la costura entre el dominio y la base de datos: si pierde un campo, se pierde
 * dinero o se pierde una reserva. Se prueba solo, sin contexto de Spring.
 */
@DisplayName("Mapeador dominio <-> entidad JPA")
class ReservaEntityMapperTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 9, 12, 9, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 9, 12, 11, 0);

    private final ReservaEntityMapper mapeador = new ReservaEntityMapper();

    @Test
    @DisplayName("Conserva todos los campos en la ida y la vuelta")
    void mapeaEnAmbosSentidos() {
        Reserva original = Reserva.crear(new CrearReservaCommand(
                "LAB-CAMARA-02", "Ana Torres", INICIO, FIN, new BigDecimal("50.00")), AHORA);

        Reserva resultado = mapeador.aDominio(mapeador.aEntidad(original));

        assertThat(resultado.id()).isEqualTo(original.id());
        assertThat(resultado.codigoEquipo()).isEqualTo("LAB-CAMARA-02");
        assertThat(resultado.solicitante()).isEqualTo("Ana Torres");
        assertThat(resultado.fechaInicio()).isEqualTo(INICIO);
        assertThat(resultado.fechaFin()).isEqualTo(FIN);
        assertThat(resultado.tarifaPorHora()).isEqualByComparingTo("50.00");
        // Sábado con descuento de laboratorio: 100 * 1.20 * 0.90
        assertThat(resultado.costoTotal()).isEqualByComparingTo("108.00");
        assertThat(resultado.estado()).isEqualTo(EstadoReserva.ACTIVA);
        assertThat(resultado.fechaCreacion()).isEqualTo(AHORA);
    }

    @Test
    @DisplayName("Guarda la clave de búsqueda del solicitante en minúsculas (regla 18)")
    void guardaLaClaveDeBusquedaEnMinusculas() {
        Reserva reserva = Reserva.crear(new CrearReservaCommand(
                "PROY-01", "  ANA Torres  ", INICIO, FIN, new BigDecimal("50.00")), AHORA);

        ReservaEntity entidad = mapeador.aEntidad(reserva);

        assertThat(entidad.getSolicitante()).isEqualTo("ANA Torres");
        assertThat(entidad.getSolicitanteBusqueda()).isEqualTo("ana torres");
    }

    @Test
    @DisplayName("Guarda el estado como texto y lo reconstruye como enumerado")
    void mapeaElEstadoComoTexto() {
        Reserva cancelada = Reserva.crear(new CrearReservaCommand(
                        "PROY-01", "Ana Torres", INICIO, FIN, new BigDecimal("50.00")), AHORA)
                .cancelar(AHORA);

        ReservaEntity entidad = mapeador.aEntidad(cancelada);

        assertThat(entidad.getEstado()).isEqualTo("CANCELADA");
        assertThat(mapeador.aDominio(entidad).estado()).isEqualTo(EstadoReserva.CANCELADA);
    }

    @Test
    @DisplayName("Reconstruye reservas antiguas que hoy ya no cumplirían las reglas temporales")
    void reconstruyeReservasDelPasado() {
        LocalDateTime inicioPasado = LocalDateTime.of(2020, 1, 9, 9, 0);
        ReservaEntity entidad = new ReservaEntity(
                java.util.UUID.randomUUID(), "PROY-01", "Ana Torres", "ana torres",
                inicioPasado, inicioPasado.plusHours(2),
                new BigDecimal("50.00"), new BigDecimal("100.00"),
                "ACTIVA", inicioPasado.minusDays(1));

        Reserva reserva = mapeador.aDominio(entidad);

        assertThat(reserva.fechaInicio()).isEqualTo(inicioPasado);
        assertThat(reserva.estado()).isEqualTo(EstadoReserva.ACTIVA);
    }
}
