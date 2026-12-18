package com.sursalud.citas.exception;

/**
 * Se lanza cuando una operación incumple una regla del negocio,
 * por ejemplo una cita duplicada (HTTP 409).
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
