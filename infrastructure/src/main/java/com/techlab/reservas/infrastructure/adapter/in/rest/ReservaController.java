package com.techlab.reservas.infrastructure.adapter.in.rest;

import com.techlab.reservas.domain.model.EstadoReserva;
import com.techlab.reservas.domain.port.in.FiltroReservasQuery;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import com.techlab.reservas.infrastructure.adapter.in.rest.dto.CrearReservaRequest;
import com.techlab.reservas.infrastructure.adapter.in.rest.dto.ReservaHttpResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Adaptador de entrada REST.
 *
 * <p>Su responsabilidad empieza y termina en el protocolo: deserializa JSON, arma el comando del
 * caso de uso, delega en el puerto de entrada y elige el código de estado de la respuesta. No
 * calcula costos, no valida horarios ni conoce el repositorio de Spring Data.</p>
 */
@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaController {

    private final ReservaUseCase reservas;

    public ReservaController(ReservaUseCase reservas) {
        this.reservas = reservas;
    }

    /** {@code POST /api/v1/reservas} → 201 con la reserva creada y su cabecera {@code Location}. */
    @PostMapping
    public ResponseEntity<ReservaHttpResponse> crear(@Valid @RequestBody CrearReservaRequest peticion) {
        ReservaResponse creada = reservas.crear(ReservaRestMapper.aComando(peticion));
        return ResponseEntity
                .created(URI.create("/api/v1/reservas/" + creada.id()))
                .body(ReservaRestMapper.aRespuestaHttp(creada));
    }

    /** {@code GET /api/v1/reservas/{id}} → 200, o 404 si no existe. */
    @GetMapping("/{id}")
    public ReservaHttpResponse obtenerPorId(@PathVariable("id") UUID id) {
        return ReservaRestMapper.aRespuestaHttp(reservas.obtenerPorId(id));
    }

    /**
     * {@code GET /api/v1/reservas} → 200 con el listado.
     * Admite los filtros opcionales {@code codigoEquipo} y {@code estado}, sueltos o combinados.
     */
    @GetMapping
    public List<ReservaHttpResponse> listar(
            @RequestParam(name = "codigoEquipo", required = false) String codigoEquipo,
            @RequestParam(name = "estado", required = false) EstadoReserva estado) {
        return reservas.listar(new FiltroReservasQuery(codigoEquipo, estado))
                .stream()
                .map(ReservaRestMapper::aRespuestaHttp)
                .toList();
    }

    /** {@code PATCH /api/v1/reservas/{id}/cancelacion} → 200 con la reserva ya cancelada. */
    @PatchMapping("/{id}/cancelacion")
    public ReservaHttpResponse cancelar(@PathVariable("id") UUID id) {
        return ReservaRestMapper.aRespuestaHttp(reservas.cancelar(id));
    }
}
