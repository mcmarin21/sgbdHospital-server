package com.gitlab.mcmarin21.sgbdhospital.service.exception;

/**
 * La operación choca con el estado actual de los datos (horario ocupado, cita ya cancelada, etc.).
 */
public class OperacionNoPermitidaException extends RuntimeException {
    public OperacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
