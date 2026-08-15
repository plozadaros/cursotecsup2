package com.techlab.reservas.domain.exception;

/**
 * Catálogo estable de códigos de error del negocio.
 *
 * <p>El código viaja en la respuesta de error de la API ({@code {"codigo": ..., "mensaje": ...}}),
 * de modo que un cliente pueda reaccionar programáticamente sin analizar textos en español.
 * La traducción de cada código a un estado HTTP es responsabilidad de la infraestructura.</p>
 */
public enum CodigoError {

    // --- Datos de entrada (400) ---
    DATOS_INVALIDOS,
    PARAMETRO_INVALIDO,
    CODIGO_EQUIPO_REQUERIDO,
    SOLICITANTE_REQUERIDO,
    FECHAS_REQUERIDAS,
    ORDEN_FECHAS_INVALIDO,
    DURACION_INVALIDA,
    INTERVALO_INVALIDO,
    TARIFA_INVALIDA,
    ANTICIPACION_INSUFICIENTE,
    ANTICIPACION_EXCESIVA,
    DIA_NO_LABORABLE,
    HORARIO_FUERA_DE_ATENCION,

    // --- Recurso inexistente (404) ---
    RESERVA_NO_ENCONTRADA,
    RECURSO_NO_ENCONTRADO,

    // --- Conflicto con el estado actual del sistema (409) ---
    HORARIO_NO_DISPONIBLE,
    RESERVA_YA_CANCELADA,
    LIMITE_RESERVAS_ACTIVAS,

    // --- Regla temporal que impide procesar una petición correcta (422) ---
    CANCELACION_FUERA_DE_PLAZO,

    // --- Fallo no previsto (500) ---
    ERROR_INTERNO
}
