package com.techlab.reservas.infrastructure.adapter.in.rest;

import com.techlab.reservas.domain.exception.CancelacionFueraDePlazoException;
import com.techlab.reservas.domain.exception.CodigoError;
import com.techlab.reservas.domain.exception.DominioException;
import com.techlab.reservas.domain.exception.HorarioNoDisponibleException;
import com.techlab.reservas.domain.exception.LimiteReservasActivasException;
import com.techlab.reservas.domain.exception.ReservaInvalidaException;
import com.techlab.reservas.domain.exception.ReservaNoEncontradaException;
import com.techlab.reservas.domain.exception.ReservaYaCanceladaException;
import com.techlab.reservas.domain.port.out.TimeProvider;
import com.techlab.reservas.infrastructure.adapter.in.rest.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * Traduce excepciones a respuestas HTTP.
 *
 * <p>Esta clase es la única que conoce a la vez el vocabulario del negocio y el de HTTP. El
 * dominio lanza excepciones con un {@link CodigoError}; aquí se decide qué estado le corresponde
 * a cada una:</p>
 *
 * <table border="1">
 *   <caption>Correspondencia entre excepciones y códigos de estado</caption>
 *   <tr><th>Excepción</th><th>Estado</th><th>Motivo</th></tr>
 *   <tr><td>ReservaInvalidaException</td><td>400</td><td>los datos incumplen una regla del modelo</td></tr>
 *   <tr><td>ReservaNoEncontradaException</td><td>404</td><td>el recurso no existe</td></tr>
 *   <tr><td>HorarioNoDisponibleException</td><td>409</td><td>choque con otra reserva activa</td></tr>
 *   <tr><td>ReservaYaCanceladaException</td><td>409</td><td>transición de estado imposible</td></tr>
 *   <tr><td>LimiteReservasActivasException</td><td>409</td><td>conflicto con el estado actual del sistema</td></tr>
 *   <tr><td>CancelacionFueraDePlazoException</td><td>422</td><td>petición correcta que una regla temporal impide procesar</td></tr>
 * </table>
 */
@RestControllerAdvice
public class ManejadorGlobalDeErrores {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorGlobalDeErrores.class);

    private final TimeProvider tiempo;

    public ManejadorGlobalDeErrores(TimeProvider tiempo) {
        this.tiempo = tiempo;
    }

    // ---------------------------------------------------------------
    // Errores de negocio
    // ---------------------------------------------------------------

    @ExceptionHandler(ReservaInvalidaException.class)
    public ResponseEntity<ErrorResponse> manejarReservaInvalida(ReservaInvalidaException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, excepcion);
    }

    @ExceptionHandler(ReservaNoEncontradaException.class)
    public ResponseEntity<ErrorResponse> manejarReservaNoEncontrada(ReservaNoEncontradaException excepcion) {
        return respuesta(HttpStatus.NOT_FOUND, excepcion);
    }

    @ExceptionHandler({
            HorarioNoDisponibleException.class,
            ReservaYaCanceladaException.class,
            LimiteReservasActivasException.class})
    public ResponseEntity<ErrorResponse> manejarConflicto(DominioException excepcion) {
        return respuesta(HttpStatus.CONFLICT, excepcion);
    }

    @ExceptionHandler(CancelacionFueraDePlazoException.class)
    public ResponseEntity<ErrorResponse> manejarCancelacionFueraDePlazo(CancelacionFueraDePlazoException excepcion) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, excepcion);
    }

    // ---------------------------------------------------------------
    // Peticiones mal formadas
    // ---------------------------------------------------------------

    /** Falla alguna anotación de validación del cuerpo JSON. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacionDeCampos(MethodArgumentNotValidException excepcion) {
        String detalle = excepcion.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + mensajeDe(error))
                .distinct()
                .collect(Collectors.joining("; "));
        return respuesta(HttpStatus.BAD_REQUEST, CodigoError.DATOS_INVALIDOS,
                detalle.isEmpty() ? "Los datos enviados no son válidos" : detalle);
    }

    /** El JSON no se puede leer: sintaxis incorrecta, fecha con formato inválido, tipo equivocado. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> manejarCuerpoIlegible(HttpMessageNotReadableException excepcion) {
        LOG.debug("Cuerpo de la petición ilegible", excepcion);
        return respuesta(HttpStatus.BAD_REQUEST, CodigoError.DATOS_INVALIDOS,
                "El cuerpo de la petición no es un JSON válido para este recurso");
    }

    /** Un identificador que no es UUID o un estado que no pertenece al enumerado. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> manejarParametroInvalido(MethodArgumentTypeMismatchException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, CodigoError.PARAMETRO_INVALIDO,
                "El valor '" + excepcion.getValue() + "' no es válido para el parámetro '"
                        + excepcion.getName() + "'");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> manejarParametroFaltante(MissingServletRequestParameterException excepcion) {
        return respuesta(HttpStatus.BAD_REQUEST, CodigoError.PARAMETRO_INVALIDO,
                "Falta el parámetro obligatorio '" + excepcion.getParameterName() + "'");
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> manejarRutaInexistente(Exception excepcion) {
        LOG.debug("Ruta no mapeada", excepcion);
        return respuesta(HttpStatus.NOT_FOUND, CodigoError.RECURSO_NO_ENCONTRADO,
                "La ruta solicitada no existe en esta API");
    }

    /** El cuerpo no viene como JSON: se responde 415 en vez de dejarlo caer en la red de seguridad. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarTipoDeContenidoNoSoportado(HttpMediaTypeNotSupportedException excepcion) {
        return respuesta(HttpStatus.UNSUPPORTED_MEDIA_TYPE, CodigoError.DATOS_INVALIDOS,
                "El tipo de contenido " + excepcion.getContentType() + " no está soportado; use application/json");
    }

    /** El método HTTP no está permitido para la ruta (por ejemplo, DELETE sobre /api/v1/reservas). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> manejarMetodoNoPermitido(HttpRequestMethodNotSupportedException excepcion) {
        return respuesta(HttpStatus.METHOD_NOT_ALLOWED, CodigoError.PARAMETRO_INVALIDO,
                "El método " + excepcion.getMethod() + " no está permitido para esta ruta");
    }

    // ---------------------------------------------------------------
    // Red de seguridad
    // ---------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorInesperado(Exception excepcion) {
        LOG.error("Error no controlado al atender la petición", excepcion);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, CodigoError.ERROR_INTERNO,
                "Ocurrió un error inesperado al procesar la solicitud");
    }

    // ---------------------------------------------------------------

    private ResponseEntity<ErrorResponse> respuesta(HttpStatus estado, DominioException excepcion) {
        return respuesta(estado, excepcion.codigo(), excepcion.getMessage());
    }

    private ResponseEntity<ErrorResponse> respuesta(HttpStatus estado, CodigoError codigo, String mensaje) {
        return ResponseEntity.status(estado)
                .body(new ErrorResponse(codigo.name(), mensaje, tiempo.ahora()));
    }

    private static String mensajeDe(FieldError error) {
        return error.getDefaultMessage() == null ? "valor inválido" : error.getDefaultMessage();
    }
}
