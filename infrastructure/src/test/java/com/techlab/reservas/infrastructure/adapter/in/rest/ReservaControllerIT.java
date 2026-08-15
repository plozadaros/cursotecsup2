package com.techlab.reservas.infrastructure.adapter.in.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.techlab.reservas.infrastructure.soporte.ConfiguracionDeTiempoDePrueba;
import com.techlab.reservas.infrastructure.soporte.RelojAjustable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.techlab.reservas.infrastructure.soporte.ConfiguracionDeTiempoDePrueba.AHORA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba 10 del enunciado: el contrato HTTP de punta a punta.
 *
 * <p>Levanta la aplicación completa sobre H2 con un reloj fijo y recorre los seis códigos de
 * estado del examen: 201, 200, 400, 404, 409 y 422.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(ConfiguracionDeTiempoDePrueba.class)
@DisplayName("Prueba 10 - API REST /api/v1/reservas")
class ReservaControllerIT {

    private static final String RUTA = "/api/v1/reservas";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private RelojAjustable reloj;

    @BeforeEach
    void reiniciarElReloj() {
        reloj.mover(AHORA);
    }

    @Nested
    @DisplayName("POST /api/v1/reservas")
    class CrearReserva {

        @Test
        @DisplayName("201 - crea la reserva, calcula el costo y devuelve la cabecera Location")
        void creaLaReserva() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("LAB-LAPTOP-01", "Ana Torres",
                                    "2026-09-10T09:00:00", "2026-09-10T13:00:00", "50.00")))
                    .andExpect(status().isCreated())
                    .andExpect(header().exists("Location"))
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.codigoEquipo").value("LAB-LAPTOP-01"))
                    .andExpect(jsonPath("$.solicitante").value("Ana Torres"))
                    .andExpect(jsonPath("$.fechaInicio").value("2026-09-10T09:00:00"))
                    .andExpect(jsonPath("$.fechaFin").value("2026-09-10T13:00:00"))
                    .andExpect(jsonPath("$.tarifaPorHora").value(50.00))
                    .andExpect(jsonPath("$.costoTotal").value(180.00))
                    .andExpect(jsonPath("$.estado").value("ACTIVA"))
                    .andExpect(jsonPath("$.fechaCreacion").value("2026-09-07T10:00:00"));
        }

        @Test
        @DisplayName("201 - normaliza el código del equipo antes de guardarlo")
        void normalizaElCodigoDelEquipo() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("  lab-laptop-01 ", "  Ana Torres  ",
                                    "2026-09-10T09:00:00", "2026-09-10T13:00:00", "50.00")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.codigoEquipo").value("LAB-LAPTOP-01"))
                    .andExpect(jsonPath("$.solicitante").value("Ana Torres"));
        }

        @Test
        @DisplayName("409 - rechaza un horario ya ocupado por otra reserva activa")
        void rechazaHorarioOcupado() throws Exception {
            crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");

            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("PROY-01", "Luis Rojas",
                                    "2026-09-10T11:00:00", "2026-09-10T13:00:00", "50.00")))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("HORARIO_NO_DISPONIBLE"))
                    .andExpect(jsonPath("$.mensaje").isNotEmpty())
                    .andExpect(jsonPath("$.fecha").value("2026-09-07T10:00:00"));
        }

        @Test
        @DisplayName("400 - rechaza una reserva en domingo con el código de error del dominio")
        void rechazaDomingo() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("PROY-01", "Ana Torres",
                                    "2026-09-13T09:00:00", "2026-09-13T11:00:00", "50.00")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DIA_NO_LABORABLE"));
        }

        @Test
        @DisplayName("400 - rechaza una tarifa igual a cero en el borde HTTP")
        void rechazaTarifaCero() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("PROY-01", "Ana Torres",
                                    "2026-09-10T09:00:00", "2026-09-10T13:00:00", "0.00")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        }

        @Test
        @DisplayName("400 - rechaza un cuerpo incompleto")
        void rechazaCuerpoIncompleto() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"codigoEquipo\":\"\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
                    .andExpect(jsonPath("$.fecha").exists());
        }

        @Test
        @DisplayName("400 - rechaza una fecha con formato inválido")
        void rechazaFechaMalFormada() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("PROY-01", "Ana Torres",
                                    "10/09/2026 09:00", "2026-09-10T13:00:00", "50.00")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"));
        }

        @Test
        @DisplayName("415 - rechaza un cuerpo que no es JSON con el formato de error de la API")
        void rechazaTipoDeContenidoNoSoportado() throws Exception {
            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("codigoEquipo=PROY-01"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS"))
                    .andExpect(jsonPath("$.fecha").exists());
        }
    }

    @Nested
    @DisplayName("GET /api/v1/reservas")
    class ConsultarReservas {

        @Test
        @DisplayName("200 - devuelve una reserva existente por su identificador")
        void devuelveLaReserva() throws Exception {
            String id = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");

            mockMvc.perform(get(RUTA + "/" + id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.costoTotal").value(200.00));
        }

        @Test
        @DisplayName("404 - devuelve el error estándar cuando la reserva no existe")
        void devuelve404SiNoExiste() throws Exception {
            mockMvc.perform(get(RUTA + "/11111111-2222-3333-4444-555555555555"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RESERVA_NO_ENCONTRADA"))
                    .andExpect(jsonPath("$.mensaje").isNotEmpty())
                    .andExpect(jsonPath("$.fecha").exists());
        }

        @Test
        @DisplayName("400 - rechaza un identificador que no es un UUID")
        void rechazaIdentificadorInvalido() throws Exception {
            mockMvc.perform(get(RUTA + "/no-es-un-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
        }

        @Test
        @DisplayName("200 - lista y filtra por código de equipo y por estado")
        void listaConFiltros() throws Exception {
            String idProyector = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T11:00:00");
            crearReservaValida("LAB-LAPTOP-01", "2026-09-10T11:00:00", "2026-09-10T13:00:00");
            mockMvc.perform(patch(RUTA + "/" + idProyector + "/cancelacion")).andExpect(status().isOk());

            mockMvc.perform(get(RUTA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));
            mockMvc.perform(get(RUTA).param("codigoEquipo", "lab-laptop-01"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].codigoEquipo").value("LAB-LAPTOP-01"));
            mockMvc.perform(get(RUTA).param("estado", "ACTIVA"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1));
            mockMvc.perform(get(RUTA).param("codigoEquipo", "PROY-01").param("estado", "CANCELADA"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(idProyector));
        }

        @Test
        @DisplayName("400 - rechaza un estado que no existe")
        void rechazaEstadoInvalido() throws Exception {
            mockMvc.perform(get(RUTA).param("estado", "PENDIENTE"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.codigo").value("PARAMETRO_INVALIDO"));
        }

        @Test
        @DisplayName("200 - acepta el estado en minúsculas")
        void aceptaElEstadoEnMinusculas() throws Exception {
            crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T11:00:00");

            mockMvc.perform(get(RUTA).param("estado", "activa"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1));
        }

        @Test
        @DisplayName("404 - una ruta desconocida también responde con el formato de error de la API")
        void rechazaRutaDesconocida() throws Exception {
            mockMvc.perform(get("/api/v1/equipos"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"))
                    .andExpect(jsonPath("$.fecha").exists());
        }
    }

    @Nested
    @DisplayName("PATCH /api/v1/reservas/{id}/cancelacion")
    class CancelarReserva {

        @Test
        @DisplayName("200 - cancela la reserva y conserva su costo")
        void cancelaLaReserva() throws Exception {
            String id = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");

            mockMvc.perform(patch(RUTA + "/" + id + "/cancelacion"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.estado").value("CANCELADA"))
                    .andExpect(jsonPath("$.costoTotal").value(200.00));
        }

        @Test
        @DisplayName("200 - tras cancelar, el horario vuelve a estar disponible")
        void liberaElHorarioAlCancelar() throws Exception {
            String id = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");
            mockMvc.perform(patch(RUTA + "/" + id + "/cancelacion")).andExpect(status().isOk());

            mockMvc.perform(post(RUTA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(cuerpo("PROY-01", "Luis Rojas",
                                    "2026-09-10T09:00:00", "2026-09-10T13:00:00", "50.00")))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("409 - rechaza la segunda cancelación de la misma reserva")
        void rechazaLaSegundaCancelacion() throws Exception {
            String id = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");
            mockMvc.perform(patch(RUTA + "/" + id + "/cancelacion")).andExpect(status().isOk());

            mockMvc.perform(patch(RUTA + "/" + id + "/cancelacion"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.codigo").value("RESERVA_YA_CANCELADA"));
        }

        @Test
        @DisplayName("422 - rechaza la cancelación con menos de dos horas de anticipación")
        void rechazaLaCancelacionTardia() throws Exception {
            String id = crearReservaValida("PROY-01", "2026-09-10T09:00:00", "2026-09-10T13:00:00");

            // El reloj avanza hasta una hora antes del inicio de la reserva.
            reloj.mover(LocalDateTime.of(2026, 9, 10, 8, 0));

            mockMvc.perform(patch(RUTA + "/" + id + "/cancelacion"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.codigo").value("CANCELACION_FUERA_DE_PLAZO"))
                    .andExpect(jsonPath("$.fecha").value("2026-09-10T08:00:00"));
        }

        @Test
        @DisplayName("404 - rechaza la cancelación de una reserva inexistente")
        void rechazaCancelarUnaReservaInexistente() throws Exception {
            mockMvc.perform(patch(RUTA + "/11111111-2222-3333-4444-555555555555/cancelacion"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.codigo").value("RESERVA_NO_ENCONTRADA"));
        }
    }

    // ------------------------------------------------------------------

    private String crearReservaValida(String codigoEquipo, String inicio, String fin) throws Exception {
        MvcResult resultado = mockMvc.perform(post(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(codigoEquipo, "Ana Torres", inicio, fin, "50.00")))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode cuerpo = json.readTree(resultado.getResponse().getContentAsString());
        String id = cuerpo.get("id").asText();
        assertThat(id).isNotBlank();
        return id;
    }

    private static String cuerpo(String codigoEquipo,
                                 String solicitante,
                                 String fechaInicio,
                                 String fechaFin,
                                 String tarifa) {
        return """
                {
                  "codigoEquipo": "%s",
                  "solicitante": "%s",
                  "fechaInicio": "%s",
                  "fechaFin": "%s",
                  "tarifaPorHora": %s
                }
                """.formatted(codigoEquipo, solicitante, fechaInicio, fechaFin, tarifa);
    }
}
