package com.techlab.reservas.infrastructure.adapter.out.persistence.mongo;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Adaptador secundario (bonificación): el mapeo hacia MongoDB se prueba sin servidor.
 *
 * <p>Interesa comprobar dos cosas: que no se pierde ningún dato y que la clave de búsqueda del
 * solicitante se guarda en minúsculas, que es lo que permite contar sus reservas sin distinguir
 * mayúsculas igual que hace el adaptador relacional.</p>
 */
@DisplayName("Mapeador dominio <-> documento de MongoDB")
class ReservaDocumentMapperTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 9, 7, 10, 0);
    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 9, 10, 9, 0);
    private static final LocalDateTime FIN = LocalDateTime.of(2026, 9, 10, 13, 0);

    private final ReservaDocumentMapper mapeador = new ReservaDocumentMapper();

    @Test
    @DisplayName("Conserva todos los campos en la ida y la vuelta")
    void mapeaEnAmbosSentidos() {
        Reserva original = Reserva.crear(new CrearReservaCommand(
                "LAB-LAPTOP-01", "Ana Torres", INICIO, FIN, new BigDecimal("50.00")), AHORA);

        Reserva resultado = mapeador.aDominio(mapeador.aDocumento(original));

        assertThat(resultado.id()).isEqualTo(original.id());
        assertThat(resultado.codigoEquipo()).isEqualTo("LAB-LAPTOP-01");
        assertThat(resultado.solicitante()).isEqualTo("Ana Torres");
        assertThat(resultado.fechaInicio()).isEqualTo(INICIO);
        assertThat(resultado.fechaFin()).isEqualTo(FIN);
        assertThat(resultado.costoTotal()).isEqualByComparingTo("180.00");
        assertThat(resultado.estado()).isEqualTo(EstadoReserva.ACTIVA);
        assertThat(resultado.fechaCreacion()).isEqualTo(AHORA);
    }

    @Test
    @DisplayName("Guarda la clave de búsqueda del solicitante en minúsculas")
    void guardaLaClaveDeBusquedaEnMinusculas() {
        Reserva reserva = Reserva.crear(new CrearReservaCommand(
                "PROY-01", "ANA Torres", INICIO, FIN, new BigDecimal("50.00")), AHORA);

        ReservaDocument documento = mapeador.aDocumento(reserva);

        assertThat(documento.getSolicitante()).isEqualTo("ANA Torres");
        assertThat(documento.getSolicitanteBusqueda()).isEqualTo("ana torres");
    }
}
