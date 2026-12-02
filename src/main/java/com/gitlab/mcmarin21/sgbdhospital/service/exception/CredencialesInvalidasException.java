package com.gitlab.mcmarin21.sgbdhospital.service.exception;

public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() {
        super("CURP o contraseña incorrectos");
    }
}
