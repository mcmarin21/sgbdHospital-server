package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.EmpleadoAdminService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** "Mi cuenta": cada empleado consulta sus propios datos con su token. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:empleado;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "hospital.tareas.habilitadas=false"
})
@AutoConfigureMockMvc
class EmpleadoControllerTest {

    @Autowired MockMvc mvc;
    @Autowired TokenService tokenService;
    @MockitoBean EmpleadoAdminService empleadoAdminService;

    @Test
    void laRecepcionistaVeSusDatos() throws Exception {
        when(empleadoAdminService.consultar(11)).thenReturn(new EmpleadoResponse(11, "Karla Domínguez Silva",
                "DOSK950101MDFMLR01", LocalDate.of(1995, 1, 1), LocalDate.of(2020, 1, 1), "Recepcionista",
                "Matutino", true, null, null, null, null, 1));

        mvc.perform(get("/v1/empleado/yo").header("Authorization", token(Perfil.RECEPCIONISTA, 11)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.numeroEmpleado").value(11))
                .andExpect(jsonPath("$.data.ventanilla").value(1));
    }

    @Test
    void unPacienteNoTieneDatosDeEmpleado() throws Exception {
        mvc.perform(get("/v1/empleado/yo").header("Authorization", token(Perfil.PACIENTE, null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinSesionNoSeVenLosConsultorios() throws Exception {
        mvc.perform(get("/v1/consultorio")).andExpect(status().isUnauthorized());
    }

    @Test
    void unDoctorVeElCatalogoDeConsultorios() throws Exception {
        mvc.perform(get("/v1/consultorio").header("Authorization", token(Perfil.DOCTOR, 4)))
                .andExpect(status().isOk());
    }

    private String token(Perfil perfil, Integer idEmpleado) {
        return "Bearer " + tokenService.emitir(new Sesion(1, perfil, "Usuario", null, idEmpleado, null)).token();
    }
}
