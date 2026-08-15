package com.techlab.reservas.infrastructure.adapter.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Representación de una reserva en la base de datos relacional.
 *
 * <p>Es una estructura de datos, no un modelo de negocio: no valida nada ni decide transiciones
 * de estado. Toda la lógica vive en {@code com.techlab.reservas.domain.model.Reserva} y el paso
 * de un mundo al otro lo hace {@link ReservaEntityMapper}.</p>
 *
 * <p>El índice sobre {@code codigo_equipo} da soporte a las dos consultas más frecuentes:
 * el filtro del listado y la detección de superposiciones.</p>
 */
@Entity
@Table(name = "reservas",
        indexes = {
                @Index(name = "idx_reservas_codigo_equipo", columnList = "codigo_equipo"),
                @Index(name = "idx_reservas_solicitante_busqueda", columnList = "solicitante_busqueda, estado")
        })
public class ReservaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "codigo_equipo", nullable = false, length = 60)
    private String codigoEquipo;

    @Column(name = "solicitante", nullable = false, length = 120)
    private String solicitante;

    /**
     * Copia en minúsculas de {@code solicitante} usada para contar reservas por persona sin
     * distinguir mayúsculas (regla 18). Guardar la clave, en lugar de aplicar {@code lower()}
     * en la consulta, permite que el índice se aproveche de verdad.
     */
    @Column(name = "solicitante_busqueda", nullable = false, length = 120)
    private String solicitanteBusqueda;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDateTime fechaInicio;

    @Column(name = "fecha_fin", nullable = false)
    private LocalDateTime fechaFin;

    @Column(name = "tarifa_por_hora", nullable = false, precision = 12, scale = 2)
    private BigDecimal tarifaPorHora;

    @Column(name = "costo_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal costoTotal;

    /** Se guarda como texto para no acoplar el esquema a la posición de los valores del enum. */
    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    /** Requerido por JPA. */
    protected ReservaEntity() {
    }

    public ReservaEntity(UUID id,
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
