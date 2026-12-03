package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoSangre;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoSangreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:paciente;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "hospital.tareas.habilitadas=false"
})
@AutoConfigureMockMvc
@Transactional
class PacienteControllerTest {

    private static final String REGISTRO = """
            {
              "curp": "ABCD010101HDFXXX01",
              "nombre": "Juan",
              "apePat": "Pérez",
              "apeMat": "López",
              "contrasena": "secreta123",
              "correo": "Juan@Correo.com",
              "telefono": "5512345678",
              "fNac": "2001-01-01",
              "tipoSangre": "o+",
              "direccion": {
                "codigoP": "07738",
                "calle": "Av. Siempre Viva",
                "numExt": "742",
                "localidad": "Lindavista",
                "municipio": "GAM",
                "entidadFed": "CDMX"
              }
            }
            """;

    @Autowired MockMvc mvc;
    @Autowired TipoSangreRepository tipoSangreRepository;
    @Autowired PacienteRepository pacienteRepository;

    @BeforeEach
    void datosCatalogo() {
        // id autogenerado (IDENTITY): no se asigna a mano.
        TipoSangre ts = new TipoSangre();
        ts.setTipo("O+");
        tipoSangreRepository.save(ts);
    }

    private void registrar() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated());
    }

    @Test
    void registraPaciente() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.curp").value("ABCD010101HDFXXX01"))
                .andExpect(jsonPath("$.correo").value("juan@correo.com"))
                .andExpect(jsonPath("$.tipoSangre").value("O+"))
                .andExpect(jsonPath("$.idUsuario").isNumber())
                .andExpect(jsonPath("$.direccion.codigoP").value("07738"))
                .andExpect(jsonPath("$.idMotivoBaja").doesNotExist())
                .andExpect(jsonPath("$", not(hasKey("contrasena"))));
    }

    @Test
    void rechazaRegistroDuplicado() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict());
    }

    @Test
    void rechazaDatosInvalidos() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"corta\",\"correo\":\"no-es-correo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.curp").exists())
                .andExpect(jsonPath("$.errores.correo").exists())
                .andExpect(jsonPath("$.errores.direccion").exists());
    }

    @Test
    void rechazaTipoSangreInexistente() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("\"tipoSangre\": \"o+\"", "\"tipoSangre\": \"XY\"")))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void rechazaContrasenaSinDosNumeros() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("secreta123", "secretas1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.contrasena").exists());
    }

    @Test
    void loginCorrecto() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"abcd010101hdfxxx01\",\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curp").value("ABCD010101HDFXXX01"))
                .andExpect(jsonPath("$.nombre").value("Juan"));
    }

    @Test
    void loginContrasenaIncorrecta() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ABCD010101HDFXXX01\",\"contrasena\":\"otra\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginUsuarioInexistente() throws Exception {
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ZZZZ010101HDFXXX01\",\"contrasena\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }
}
