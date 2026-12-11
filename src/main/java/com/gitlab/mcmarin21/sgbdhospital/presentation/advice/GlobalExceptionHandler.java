package com.gitlab.mcmarin21.sgbdhospital.presentation.advice;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.CredencialesInvalidasException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Respuesta> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
        // Errores de objeto (sin campo), p. ej. validaciones de clase
        ex.getBindingResult().getGlobalErrors()
                .forEach(e -> errores.putIfAbsent(e.getObjectName(), e.getDefaultMessage()));
        // El mensaje lleva la causa para que el cliente la pueda mostrar tal cual (RF 1.2.2: error con la causa)
        String detalle = errores.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, detalle.isEmpty() ? "Datos inválidos" : "Datos inválidos: " + detalle, errores);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Respuesta> jsonInvalido(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "JSON mal formado o con tipos incorrectos", Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Respuesta> parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Parámetro con formato inválido", Map.of(ex.getName(), "Formato inválido"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Respuesta> parametroFaltante(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST, "Falta un parámetro", Map.of(ex.getParameterName(), "Es obligatorio"));
    }

    @ExceptionHandler(RecursoDuplicadoException.class)
    public ResponseEntity<Respuesta> duplicado(RecursoDuplicadoException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(OperacionNoPermitidaException.class)
    public ResponseEntity<Respuesta> noPermitida(OperacionNoPermitidaException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Respuesta> noEncontrado(RecursoNoEncontradoException ex) {
        return build(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<Respuesta> accesoDenegado(AccesoDenegadoException ex) {
        return build(HttpStatus.FORBIDDEN, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<Respuesta> credenciales(CredencialesInvalidasException ex) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage(), Map.of());
    }

    /**
     * Lo demás: las excepciones propias de Spring (404, 405, 415...) conservan su código;
     * cualquier otra cosa es un 500 sin detalles internos.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Respuesta> otro(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse er) {
            HttpStatusCode status = er.getStatusCode();
            String detalle = er.getBody().getDetail();
            return ResponseEntity.status(status).body(Respuesta.fallo(detalle == null ? "Error en la petición" : detalle, null));
        }
        log.error("Error no controlado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", Map.of());
    }

    private static ResponseEntity<Respuesta> build(HttpStatus status, String mensaje, Map<String, String> errores) {
        return ResponseEntity.status(status).body(Respuesta.fallo(mensaje, errores));
    }
}
