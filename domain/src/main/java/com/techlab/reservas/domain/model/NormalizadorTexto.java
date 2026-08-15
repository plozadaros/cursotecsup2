package com.techlab.reservas.domain.model;

import java.util.Locale;

/**
 * Normalización de los campos de texto de una reserva (reglas 17 y 18).
 *
 * <p>Vive en el dominio porque el resultado de normalizar es el valor canónico con el que se
 * aplican las demás reglas y con el que se guarda la reserva. La capa de aplicación reutiliza
 * estos métodos al filtrar listados, de modo que buscar {@code lab-laptop-01} encuentre lo mismo
 * que buscar {@code LAB-LAPTOP-01}.</p>
 */
public final class NormalizadorTexto {

    private NormalizadorTexto() {
        throw new AssertionError("Clase de utilidades: no se instancia");
    }

    /**
     * Regla 17: se eliminan espacios laterales y se convierte a mayúsculas.
     * Se usa {@link Locale#ROOT} para que el resultado no dependa del idioma del servidor.
     */
    public static String normalizarCodigoEquipo(String valor) {
        return valor == null ? null : valor.trim().toUpperCase(Locale.ROOT);
    }

    /** Regla 18: el nombre se guarda sin espacios laterales, respetando mayúsculas y minúsculas. */
    public static String normalizarSolicitante(String valor) {
        return valor == null ? null : valor.trim();
    }

    public static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
