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

    /**
     * Regla 18: clave con la que se comparan dos nombres de solicitante sin distinguir
     * mayúsculas de minúsculas.
     *
     * <p>Vive en el dominio porque el criterio de igualdad entre solicitantes es una regla de
     * negocio, no un detalle de cada base de datos: los adaptadores de PostgreSQL y de MongoDB
     * la usan para guardar el mismo valor de búsqueda y contar igual.</p>
     */
    public static String claveDeBusquedaSolicitante(String valor) {
        String normalizado = normalizarSolicitante(valor);
        return normalizado == null ? null : normalizado.toLowerCase(Locale.ROOT);
    }

    public static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
