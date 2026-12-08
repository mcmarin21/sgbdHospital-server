package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaCanceladaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmergenciaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.SolicitudService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La resolución de una emergencia regresa la solicitud y las citas que se cancelaron. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:solicitud;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "hospital.tareas.habilitadas=false"
})
@AutoConfigureMockMvc
class SolicitudControllerTest {

    @Autowired MockMvc mvc;
    @Autowired TokenService tokenService;
    @MockitoBean SolicitudService solicitudService;

    @Test
    void alAprobarSeRegresanLasCitasCanceladas() throws Exception {
        LocalDateTime hoy = LocalDate.now().atTime(10, 0);
        CitaCanceladaResponse cita = new CitaCanceladaResponse(9, hoy, "HERJ851120HDFRMS08",
                "José Luis Hernández", "Cardiología", new BigDecimal("500.00"));
        when(solicitudService.resolverEmergencia(eq(5), eq(true), eq(3))).thenReturn(new EmergenciaResponse(
                5, 4, "Doctor", LocalDate.now(), "Accidente", "Aprobada", hoy, 3, hoy, List.of(cita)));

        mvc.perform(post("/v1/emergencia/5/resolucion").header("Authorization", token())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"aprobar\": true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Emergencia aprobada"))
                .andExpect(jsonPath("$.data.estado").value("Aprobada"))
                .andExpect(jsonPath("$.data.citasCanceladas[0].idCita").value(9))
                .andExpect(jsonPath("$.data.citasCanceladas[0].montoReembolsado").value(500.00));
    }

    private String token() {
        return "Bearer " + tokenService.emitir(new Sesion(3, Perfil.RECEPCIONISTA, "Recepción", null, 3, null)).token();
    }
}
