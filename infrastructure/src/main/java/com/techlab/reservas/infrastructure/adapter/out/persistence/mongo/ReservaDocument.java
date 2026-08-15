package com.techlab.reservas.infrastructure.adapter.out.persistence.mongo;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Representación de una reserva en MongoDB (adaptador secundario, bonificación del examen).
 *
 * <p>Como en el mundo relacional, es una estructura de datos sin reglas. El campo
 * {@code solicitanteBusqueda} guarda el nombre en minúsculas para poder contar las reservas de una
 * persona sin distinguir mayúsculas y sin recurrir a expresiones regulares, que no aprovechan
 * el índice.</p>
 */
@Document(collection = "reservas")
public class ReservaDocument {

    @Id
    private UUID id;

    @Indexed(name = "idx_reservas_codigo_equipo")
    private String codigoEquipo;

    private String solicitante;

    @Indexed(name = "idx_reservas_solicitante_busqueda")
    private String solicitanteBusqueda;

    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private BigDecimal tarifaPorHora;
    private BigDecimal costoTotal;
    private String estado;
    private LocalDateTime fechaCreacion;

    public ReservaDocument() {
    }

    public ReservaDocument(UUID id,
                           String codigoEquipo,
                           String solicitante,
                           String solicitanteBusqueda,
                           LocalDateTime fechaInicio,
                           LocalDateTime fechaFin,
                           BigDecimal tarifaPorHora,
                           BigDecimal costoTotal,
                           String estado,
                           LocalDateTime fechaCreacion) {
        this.id = id;
        this.codigoEquipo = codigoEquipo;
        this.solicitante = solicitante;
        this.solicitanteBusqueda = solicitanteBusqueda;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.tarifaPorHora = tarifaPorHora;
        this.costoTotal = costoTotal;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
    }

    public UUID getId() {
        return id;
    }

    public String getCodigoEquipo() {
        return codigoEquipo;
    }

    public String getSolicitante() {
        return solicitante;
    }

    public String getSolicitanteBusqueda() {
        return solicitanteBusqueda;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public BigDecimal getTarifaPorHora() {
        return tarifaPorHora;
    }

    public BigDecimal getCostoTotal() {
        return costoTotal;
    }

    public String getEstado() {
        return estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
