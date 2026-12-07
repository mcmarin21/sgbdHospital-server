package com.gitlab.mcmarin21.sgbdhospital.presentation.advice;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.Respuesta;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Envuelve lo que regresan los controladores en {@code {error: false, mensaje: "OK", data: ...}}.
 * Si el controlador ya regresa una {@link Respuesta} (acciones con su propio mensaje) se deja igual.
 */
@RestControllerAdvice(basePackages = "com.gitlab.mcmarin21.sgbdhospital.presentation.controller")
public class RespuestaAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        Class<?> tipo = returnType.getParameterType();
        return tipo != String.class && tipo != byte[].class;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType,
                                  Class<? extends HttpMessageConverter<?>> converterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof Respuesta || !MediaType.APPLICATION_JSON.isCompatibleWith(contentType)) {
            return body;
        }
        return Respuesta.ok("OK", body);
    }
}
