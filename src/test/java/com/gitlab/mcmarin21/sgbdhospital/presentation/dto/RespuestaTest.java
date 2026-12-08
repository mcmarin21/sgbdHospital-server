package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RespuestaTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void sinInformacionSoloLlevaErrorYMensaje() {
        assertThat(json.writeValueAsString(Respuesta.ok("Paciente registrado")))
                .isEqualTo("{\"error\":false,\"mensaje\":\"Paciente registrado\"}");
    }

    @Test
    void unaListaVaciaSiLlegaComoData() {
        assertThat(json.writeValueAsString(Respuesta.ok("OK", List.of())))
                .isEqualTo("{\"error\":false,\"mensaje\":\"OK\",\"data\":[]}");
    }

    @Test
    void losErroresPorCampoSoloAparecenSiHay() {
        assertThat(json.writeValueAsString(Respuesta.fallo("No existe", Map.of())))
                .isEqualTo("{\"error\":true,\"mensaje\":\"No existe\"}");
        assertThat(json.writeValueAsString(Respuesta.fallo("Datos inválidos", Map.of("curp", "obligatorio"))))
                .isEqualTo("{\"error\":true,\"mensaje\":\"Datos inválidos\",\"errores\":{\"curp\":\"obligatorio\"}}");
    }
}
