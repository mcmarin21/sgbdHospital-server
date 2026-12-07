package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

/**
 * Forma de todas las respuestas del servidor: {@code {error, mensaje}} y, solo si hay información que regresar,
 * {@code data}. En los errores de validación {@code errores} trae el mensaje de cada campo.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Respuesta(boolean error, String mensaje, Object data,
                        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> errores) {

    public static Respuesta ok(String mensaje) {
        return new Respuesta(false, mensaje, null, null);
    }

    public static Respuesta ok(String mensaje, Object data) {
        return new Respuesta(false, mensaje, data, null);
    }

    public static Respuesta fallo(String mensaje, Map<String, String> errores) {
        return new Respuesta(true, mensaje, null, errores);
    }
}
