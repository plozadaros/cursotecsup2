package com.techlab.reservas.application.usecase;

import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.exception.LimiteReservasActivasException;
import com.techlab.reservas.domain.exception.ReservaNoEncontradaException;
import com.techlab.reservas.domain.model.PoliticaReservas;
import com.techlab.reservas.domain.model.Reserva;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;
import com.techlab.reservas.domain.port.in.FiltroReservasQuery;
import com.techlab.reservas.domain.port.in.ReservaResponse;
import com.techlab.reservas.domain.port.in.ReservaUseCase;
import com.techlab.reservas.domain.port.out.ReservaRepositoryPort;
import com.techlab.reservas.domain.port.out.TimeProvider;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Implementación de los casos de uso de reservas.
 *
 * <p>Esta clase <b>orquesta</b>; no decide reglas que el dominio pueda resolver solo. Su trabajo es:</p>
 * <ol>
 *   <li>obtener la fecha actual desde el puerto de tiempo;</li>
 *   <li>pedir al dominio que construya o transforme la reserva;</li>
 *   <li>consultar por el puerto de salida aquello que el dominio no puede saber
 *       (si el horario está ocupado, cuántas reservas futuras tiene el solicitante, si existe la reserva);</li>
 *   <li>persistir el resultado.</li>
 * </ol>
 *
 * <p>Es Java puro y sin anotaciones: se instancia desde una clase de configuración de Spring en el
 * módulo de infraestructura, y en las pruebas se construye a mano con dobles en memoria. Por eso
 * las reglas de negocio pueden probarse sin levantar el contexto de Spring ni una base de datos.</p>
 */
public class ReservaService implements ReservaUseCase {

    private final ReservaRepositoryPort repositorio;
    private final TimeProvider tiempo;

    public ReservaService(ReservaRepositoryPort repositorio, TimeProvider tiempo) {
        this.repositorio = Objects.requireNonNull(repositorio, "El puerto de persistencia es obligatorio");
        this.tiempo = Objects.requireNonNull(tiempo, "El puerto de tiempo es obligatorio");
    }

    @Override
    public ReservaResponse crear(CrearReservaCommand comando) {
        var ahora = tiempo.ahora();

        // 1. El dominio valida sus propias reglas y calcula el costo. Si algo falla, no se toca la base.
        Reserva reserva = Reserva.crear(comando, ahora);

        // 2. Regla 6: el solapamiento necesita mirar otros registros, por eso se resuelve aquí.
        if (repositorio.existeSuperposicion(reserva.codigoEquipo(), reserva.fechaInicio(), reserva.fechaFin())) {
            throw new HorarioNoDisponibleException(reserva.codigoEquipo());
        }

        // 3. Regla 16: el cupo de reservas futuras activas también depende del estado del sistema.
        long futurasActivas = repositorio.contarReservasFuturasActivas(reserva.solicitante(), ahora);
        if (futurasActivas >= PoliticaReservas.MAXIMO_RESERVAS_FUTURAS_ACTIVAS) {
            throw new LimiteReservasActivasException(
                    reserva.solicitante(), PoliticaReservas.MAXIMO_RESERVAS_FUTURAS_ACTIVAS);
        }

        return ReservaResponse.desde(repositorio.guardar(reserva));
    }

    @Override
    public ReservaResponse obtenerPorId(UUID id) {
        Objects.requireNonNull(id, "El identificador es obligatorio");
        return ReservaResponse.desde(buscarOFallar(id));
    }

    @Override
    public List<ReservaResponse> listar(FiltroReservasQuery filtro) {
        FiltroReservasQuery filtroAplicado = filtro == null ? FiltroReservasQuery.sinFiltros() : filtro;
        return repositorio.buscar(filtroAplicado.codigoEquipo(), filtroAplicado.estado())
                .stream()
                .map(ReservaResponse::desde)
                .toList();
    }

    @Override
    public ReservaResponse cancelar(UUID id) {
        Objects.requireNonNull(id, "El identificador es obligatorio");

        Reserva reserva = buscarOFallar(id);
        // El dominio decide si la transición es posible y si se está dentro del plazo.
        Reserva cancelada = reserva.cancelar(tiempo.ahora());
        // Nunca se borra: se guarda la misma reserva con el nuevo estado (regla de cancelación 4).
        return ReservaResponse.desde(repositorio.guardar(cancelada));
    }

    private Reserva buscarOFallar(UUID id) {
        return repositorio.buscarPorId(id).orElseThrow(() -> new ReservaNoEncontradaException(id));
    }
}
