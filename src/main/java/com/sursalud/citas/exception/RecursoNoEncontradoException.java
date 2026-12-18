package com.sursalud.citas.exception;

/**
 * Se lanza cuando no existe el registro solicitado (HTTP 404).
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
