package com.techlab.reservas.domain.model;

import com.techlab.reservas.domain.exception.CancelacionFueraDePlazoException;
import com.techlab.reservas.domain.exception.CodigoError;
import com.techlab.reservas.domain.exception.ReservaInvalidaException;
import com.techlab.reservas.domain.exception.ReservaYaCanceladaException;
import com.techlab.reservas.domain.port.in.CrearReservaCommand;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Raíz del modelo de dominio: una reserva de un equipo de TechLab.
 *
 * <p>La clase es inmutable y solo puede construirse por dos caminos:</p>
 * <ul>
 *   <li>{@link #crear(CrearReservaCommand, LocalDateTime)}, que aplica todas las reglas que se
 *       deciden con los datos de la propia reserva y calcula su costo;</li>
 *   <li>{@link #reconstruir}, reservado para los adaptadores de persistencia, que rehidratan
 *       reservas ya validadas en el pasado.</li>
 * </ul>
 *
 * <p>Al ser inmutable, {@link #cancelar(LocalDateTime)} devuelve una nueva instancia y el costo
 * total original queda intacto por construcción (regla de cancelación 5).</p>
 *
 * <p>La fecha actual siempre llega como argumento: el dominio nunca llama a
 * {@code LocalDateTime.now()}, de modo que todas las reglas temporales son determinísticas
 * y comprobables sin trucos.</p>
 */
public final class Reserva {

    private final UUID id;
    private final String codigoEquipo;
    private final String solicitante;
    private final LocalDateTime fechaInicio;
    private final LocalDateTime fechaFin;
    private final BigDecimal tarifaPorHora;
    private final BigDecimal costoTotal;
    private final EstadoReserva estado;
    private final LocalDateTime fechaCreacion;

    private Reserva(UUID id,
                    String codigoEquipo,
                    String solicitante,
                    LocalDateTime fechaInicio,
                    LocalDateTime fechaFin,
                    BigDecimal tarifaPorHora,
                    BigDecimal costoTotal,
                    EstadoReserva estado,
                    LocalDateTime fechaCreacion) {
        this.id = id;
        this.codigoEquipo = codigoEquipo;
        this.solicitante = solicitante;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.tarifaPorHora = tarifaPorHora;
        this.costoTotal = costoTotal;
        this.estado = estado;
        this.fechaCreacion = fechaCreacion;
    }

    /**
     * Crea una reserva nueva aplicando las reglas 1 a 5 y 7 a 20 del enunciado.
     *
     * <p>Las dos reglas restantes —superposición de horarios (6) y máximo de reservas futuras
     * activas (16)— necesitan consultar otros registros, por lo que las resuelve el caso de uso
     * a través del puerto de salida.</p>
     *
     * @param comando datos de entrada sin normalizar
     * @param ahora   fecha y hora actual, provista por el puerto de tiempo
     * @throws ReservaInvalidaException si alguna regla no se cumple
     */
    public static Reserva crear(CrearReservaCommand comando, LocalDateTime ahora) {
        Objects.requireNonNull(comando, "El comando de creación es obligatorio");
        Objects.requireNonNull(ahora, "La fecha actual es obligatoria");

        // Regla 17 y 18: primero se normaliza, después se valida y se guarda el valor canónico.
        String codigoEquipo = NormalizadorTexto.normalizarCodigoEquipo(comando.codigoEquipo());
        String solicitante = NormalizadorTexto.normalizarSolicitante(comando.solicitante());

        validarIdentificacion(codigoEquipo, solicitante);
        validarFechas(comando.fechaInicio(), comando.fechaFin(), ahora);
        BigDecimal tarifaPorHora = validarTarifa(comando.tarifaPorHora());

        BigDecimal costoTotal = CalculadoraCosto.calcular(
                codigoEquipo, comando.fechaInicio(), comando.fechaFin(), tarifaPorHora);

        // Reglas 19 y 20: toda reserva nace ACTIVA, con identificador y fecha de creación propios.
        return new Reserva(
                UUID.randomUUID(),
                codigoEquipo,
                solicitante,
                comando.fechaInicio(),
                comando.fechaFin(),
                tarifaPorHora,
                costoTotal,
                EstadoReserva.ACTIVA,
                ahora);
    }

    /**
     * Reconstruye una reserva ya existente sin volver a aplicar reglas temporales.
     *
     * <p>Lo usan los adaptadores de persistencia: una reserva del pasado es perfectamente válida
     * aunque hoy ya no cumpla la anticipación mínima de dos horas.</p>
     */
    public static Reserva reconstruir(UUID id,
                                      String codigoEquipo,
                                      String solicitante,
                                      LocalDateTime fechaInicio,
                                      LocalDateTime fechaFin,
                                      BigDecimal tarifaPorHora,
                                      BigDecimal costoTotal,
                                      EstadoReserva estado,
                                      LocalDateTime fechaCreacion) {
        return new Reserva(
                Objects.requireNonNull(id, "El identificador es obligatorio"),
                Objects.requireNonNull(codigoEquipo, "El código del equipo es obligatorio"),
                Objects.requireNonNull(solicitante, "El solicitante es obligatorio"),
                Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria"),
                Objects.requireNonNull(fechaFin, "La fecha de fin es obligatoria"),
                Objects.requireNonNull(tarifaPorHora, "La tarifa por hora es obligatoria"),
                Objects.requireNonNull(costoTotal, "El costo total es obligatorio"),
                Objects.requireNonNull(estado, "El estado es obligatorio"),
                Objects.requireNonNull(fechaCreacion, "La fecha de creación es obligatoria"));
    }

    /**
     * Devuelve una copia cancelada de esta reserva.
     *
     * @param ahora fecha y hora actual, provista por el puerto de tiempo
     * @throws ReservaYaCanceladaException        si la reserva no está activa (transición inválida)
     * @throws CancelacionFueraDePlazoException   si faltan menos de dos horas para el inicio
     */
    public Reserva cancelar(LocalDateTime ahora) {
        Objects.requireNonNull(ahora, "La fecha actual es obligatoria");

        // Regla de cancelación 2 y 4: solo una reserva ACTIVA puede pasar a CANCELADA.
        if (!estado.permiteTransicionA(EstadoReserva.CANCELADA)) {
            throw new ReservaYaCanceladaException(id, estado);
        }
        // Regla de cancelación 3: al menos dos horas de anticipación.
        if (!puedeCancelarseEn(ahora)) {
            throw new CancelacionFueraDePlazoException(
                    id, PoliticaReservas.ANTICIPACION_MINIMA_CANCELACION.toHours());
        }
        // El costo total y la fecha de creación se copian sin tocar: cancelar no recalcula nada.
        return new Reserva(id, codigoEquipo, solicitante, fechaInicio, fechaFin,
                tarifaPorHora, costoTotal, EstadoReserva.CANCELADA, fechaCreacion);
    }

    /** Indica si, en el instante dado, todavía se está dentro del plazo para cancelar. */
    public boolean puedeCancelarseEn(LocalDateTime ahora) {
        LocalDateTime limite = fechaInicio.minus(PoliticaReservas.ANTICIPACION_MINIMA_CANCELACION);
        return !limite.isBefore(ahora);
    }

    /** Una reserva bloquea el horario del equipo mientras esté activa (regla 6). */
    public boolean bloqueaHorario() {
        return estado.esActiva();
    }

    // ------------------------------------------------------------------
    // Validaciones de las reglas que solo dependen de los datos propios
    // ------------------------------------------------------------------

    private static void validarIdentificacion(String codigoEquipo, String solicitante) {
        // Regla 1
        if (NormalizadorTexto.estaVacio(codigoEquipo)) {
            throw new ReservaInvalidaException(CodigoError.CODIGO_EQUIPO_REQUERIDO,
                    "El código del equipo es obligatorio");
        }
        if (codigoEquipo.length() > PoliticaReservas.LONGITUD_MAXIMA_CODIGO_EQUIPO) {
            throw new ReservaInvalidaException(CodigoError.CODIGO_EQUIPO_REQUERIDO,
                    "El código del equipo no puede superar los "
                            + PoliticaReservas.LONGITUD_MAXIMA_CODIGO_EQUIPO + " caracteres");
        }
        // Regla 2
        if (NormalizadorTexto.estaVacio(solicitante)) {
            throw new ReservaInvalidaException(CodigoError.SOLICITANTE_REQUERIDO,
                    "El nombre del solicitante es obligatorio");
        }
        if (solicitante.length() > PoliticaReservas.LONGITUD_MAXIMA_SOLICITANTE) {
            throw new ReservaInvalidaException(CodigoError.SOLICITANTE_REQUERIDO,
                    "El nombre del solicitante no puede superar los "
                            + PoliticaReservas.LONGITUD_MAXIMA_SOLICITANTE + " caracteres");
        }
    }

    private static void validarFechas(LocalDateTime fechaInicio, LocalDateTime fechaFin, LocalDateTime ahora) {
        if (fechaInicio == null || fechaFin == null) {
            throw new ReservaInvalidaException(CodigoError.FECHAS_REQUERIDAS,
                    "La fecha de inicio y la fecha de fin son obligatorias");
        }
        // Regla 3
        if (!fechaInicio.isBefore(fechaFin)) {
            throw new ReservaInvalidaException(CodigoError.ORDEN_FECHAS_INVALIDO,
                    "La fecha de inicio debe ser anterior a la fecha de fin");
        }
        // Regla 15
        validarBloquesDeMediaHora(fechaInicio, "inicio");
        validarBloquesDeMediaHora(fechaFin, "fin");
        // Regla 4
        validarDuracion(fechaInicio, fechaFin);
        // Regla 14
        validarHorarioDeAtencion(fechaInicio, fechaFin);
        // Regla 13
        if (fechaInicio.getDayOfWeek() == PoliticaReservas.DIA_CERRADO) {
            throw new ReservaInvalidaException(CodigoError.DIA_NO_LABORABLE,
                    "El centro permanece cerrado los domingos");
        }
        // Reglas 11 y 12
        validarAnticipacion(fechaInicio, ahora);
    }

    private static void validarBloquesDeMediaHora(LocalDateTime fecha, String extremo) {
        boolean minutoValido = fecha.getMinute() % PoliticaReservas.MINUTOS_POR_BLOQUE == 0;
        boolean sinSegundos = fecha.getSecond() == 0 && fecha.getNano() == 0;
        if (!minutoValido || !sinSegundos) {
            throw new ReservaInvalidaException(CodigoError.INTERVALO_INVALIDO,
                    "La hora de " + extremo + " debe caer en un bloque de 30 minutos (minutos 00 o 30)");
        }
    }

    private static void validarDuracion(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        Duration duracion = Duration.between(fechaInicio, fechaFin);
        if (duracion.compareTo(PoliticaReservas.DURACION_MINIMA) < 0) {
            throw new ReservaInvalidaException(CodigoError.DURACION_INVALIDA,
                    "La duración mínima de una reserva es de "
                            + PoliticaReservas.DURACION_MINIMA.toHours() + " hora");
        }
        if (duracion.compareTo(PoliticaReservas.DURACION_MAXIMA) > 0) {
            throw new ReservaInvalidaException(CodigoError.DURACION_INVALIDA,
                    "La duración máxima de una reserva es de "
                            + PoliticaReservas.DURACION_MAXIMA.toHours() + " horas");
        }
    }

    private static void validarHorarioDeAtencion(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        if (!fechaInicio.toLocalDate().equals(fechaFin.toLocalDate())) {
            throw new ReservaInvalidaException(CodigoError.HORARIO_FUERA_DE_ATENCION,
                    "La reserva no puede extenderse al día siguiente");
        }
        if (fechaInicio.toLocalTime().isBefore(PoliticaReservas.HORA_APERTURA)
                || fechaFin.toLocalTime().isAfter(PoliticaReservas.HORA_CIERRE)) {
            throw new ReservaInvalidaException(CodigoError.HORARIO_FUERA_DE_ATENCION,
                    "El horario de atención es de " + PoliticaReservas.HORA_APERTURA
                            + " a " + PoliticaReservas.HORA_CIERRE);
        }
    }

    private static void validarAnticipacion(LocalDateTime fechaInicio, LocalDateTime ahora) {
        // Regla 11
        if (fechaInicio.isBefore(ahora.plus(PoliticaReservas.ANTICIPACION_MINIMA))) {
            throw new ReservaInvalidaException(CodigoError.ANTICIPACION_INSUFICIENTE,
                    "La reserva debe solicitarse con al menos "
                            + PoliticaReservas.ANTICIPACION_MINIMA.toHours() + " horas de anticipación");
        }
        // Regla 12
        if (fechaInicio.isAfter(ahora.plusDays(PoliticaReservas.DIAS_MAXIMOS_DE_ANTICIPACION))) {
            throw new ReservaInvalidaException(CodigoError.ANTICIPACION_EXCESIVA,
                    "No se puede reservar con más de "
                            + PoliticaReservas.DIAS_MAXIMOS_DE_ANTICIPACION + " días de anticipación");
        }
    }

    private static BigDecimal validarTarifa(BigDecimal tarifaPorHora) {
        if (tarifaPorHora == null) {
            throw new ReservaInvalidaException(CodigoError.TARIFA_INVALIDA,
                    "La tarifa por hora es obligatoria");
        }
        // Se normaliza a la misma escala con la que se persiste, para que el valor devuelto por la
        // API y el guardado en la base de datos coincidan siempre.
        BigDecimal tarifaNormalizada =
                tarifaPorHora.setScale(PoliticaReservas.ESCALA_MONETARIA, PoliticaReservas.MODO_REDONDEO);
        // Regla 5
        if (tarifaNormalizada.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReservaInvalidaException(CodigoError.TARIFA_INVALIDA,
                    "La tarifa por hora debe ser mayor que cero");
        }
        return tarifaNormalizada;
    }

    // ------------------------------------------------------------------
    // Accesores
    // ------------------------------------------------------------------

    public UUID id() {
        return id;
    }

    public String codigoEquipo() {
        return codigoEquipo;
    }

    public String solicitante() {
        return solicitante;
    }

    public LocalDateTime fechaInicio() {
        return fechaInicio;
    }

    public LocalDateTime fechaFin() {
        return fechaFin;
    }

    public BigDecimal tarifaPorHora() {
        return tarifaPorHora;
    }

    public BigDecimal costoTotal() {
        return costoTotal;
    }

    public EstadoReserva estado() {
        return estado;
    }

    public LocalDateTime fechaCreacion() {
        return fechaCreacion;
    }

    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Reserva reserva)) {
            return false;
        }
        return id.equals(reserva.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Reserva{id=" + id
                + ", codigoEquipo='" + codigoEquipo + '\''
                + ", solicitante='" + solicitante + '\''
                + ", fechaInicio=" + fechaInicio
                + ", fechaFin=" + fechaFin
                + ", costoTotal=" + costoTotal
                + ", estado=" + estado + '}';
    }
}
