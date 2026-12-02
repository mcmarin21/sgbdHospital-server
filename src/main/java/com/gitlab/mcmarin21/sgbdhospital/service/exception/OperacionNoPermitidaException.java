package com.gitlab.mcmarin21.sgbdhospital.service.exception;


public class OperacionNoPermitidaException extends RuntimeException {
    public OperacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
