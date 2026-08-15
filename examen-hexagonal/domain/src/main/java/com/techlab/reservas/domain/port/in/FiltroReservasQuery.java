package com.techlab.reservas.domain.port.in;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.model.NormalizadorTexto;

/**
 * Filtros opcionales del listado de reservas. Un {@code null} significa «no filtrar por este campo».
 *
 * <p>El código del equipo se normaliza al construir el filtro, de modo que
 * {@code ?codigoEquipo=lab-laptop-01} y {@code ?codigoEquipo=LAB-LAPTOP-01} devuelvan lo mismo.</p>
 */
public record FiltroReservasQuery(String codigoEquipo, EstadoReserva estado) {

    public FiltroReservasQuery {
        codigoEquipo = NormalizadorTexto.estaVacio(codigoEquipo)
                ? null
                : NormalizadorTexto.normalizarCodigoEquipo(codigoEquipo);
    }

    public static FiltroReservasQuery sinFiltros() {
        return new FiltroReservasQuery(null, null);
    }
}
