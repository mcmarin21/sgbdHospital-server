package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Servicio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoServicio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.ServicioRepository;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.TokenService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Permisos y validaciones de la caja (las reglas de cobro están en CajaServiceTest). */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:caja;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS dbo",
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
class CajaControllerTest {

    @Autowired MockMvc mvc;
    @Autowired TokenService tokenService;
    @Autowired ServicioRepository servicioRepository;
    @Autowired EntityManager entityManager;

    @BeforeEach
    void catalogo() {
        servicio("Curación", "Curación", "150.00");
        servicio("Inyección", "Inyección", "50.00");
        servicio("Rayos X", "Estudio", "500.00");
        servicio("Aplicación de vacuna", "Vacunación", "50.00");
    }

    @Test
    void sinSesionNoSeCobra() throws Exception {
        mvc.perform(post("/v1/caja/venta").contentType(MediaType.APPLICATION_JSON).content(curacion()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unPacienteNoCobra() throws Exception {
        mvc.perform(post("/v1/caja/venta").header("Authorization", token(Perfil.PACIENTE))
                        .contentType(MediaType.APPLICATION_JSON).content(curacion()))
                .andExpect(status().isForbidden());
    }

    @Test
    void laAdministracionConsultaPeroNoCobra() throws Exception {
        mvc.perform(post("/v1/caja/venta").header("Authorization", token(Perfil.ADMINISTRADOR))
                        .contentType(MediaType.APPLICATION_JSON).content(curacion()))
                .andExpect(status().isForbidden());
    }

    @Test
    void laRecepcionVeSoloLosServiciosQueSeCobranEnCaja() throws Exception {
        // La aplicación de vacuna no aparece: se agrega sola al cobrar una vacuna
        mvc.perform(get("/v1/caja/servicio").header("Authorization", token(Perfil.RECEPCIONISTA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].nombre", containsInAnyOrder("Curación", "Inyección", "Rayos X")));
    }

    @Test
    void unConceptoConProductoYServicioSeRechaza() throws Exception {
        mvc.perform(post("/v1/caja/venta").header("Authorization", token(Perfil.RECEPCIONISTA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"conceptos": [{"claveProducto": 1, "idServicio": 2, "cantidad": 1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasKey("conceptos[0].productoOServicio")));
    }

    @Test
    void unCobroSinConceptosSeRechaza() throws Exception {
        mvc.perform(post("/v1/caja/venta").header("Authorization", token(Perfil.RECEPCIONISTA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"conceptos\": []}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasKey("conceptos")));
    }

    @Test
    void unaCurpInvalidaDelClienteSeRechaza() throws Exception {
        mvc.perform(post("/v1/caja/venta").header("Authorization", token(Perfil.RECEPCIONISTA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cliente": {"nombre": "Mario", "curp": "ABC"},
                                 "conceptos": [{"idServicio": 1, "cantidad": 1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasKey("cliente.curp")));
    }

    @Test
    void unPacienteNoVeLasVacunasDeOtro() throws Exception {
        mvc.perform(get("/v1/paciente/OTRO900101HDFXXX01/vacuna").header("Authorization", token(Perfil.PACIENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinSesionNoSeVenLasVacunas() throws Exception {
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01/vacuna"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void laAdministracionNoVeElCatalogoDeVacunasDeCaja() throws Exception {
        mvc.perform(get("/v1/caja/vacuna").header("Authorization", token(Perfil.ADMINISTRADOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void laRecepcionNoRegistraLaRealizacionDeUnEstudio() throws Exception {
        mvc.perform(post("/v1/estudio/1/realizacion").header("Authorization", token(Perfil.RECEPCIONISTA))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fDisponible\": \"2030-01-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unDoctorNoEntregaResultados() throws Exception {
        mvc.perform(post("/v1/estudio/1/entrega").header("Authorization", token(Perfil.DOCTOR)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unPacienteNoVeLosEstudiosDeOtro() throws Exception {
        mvc.perform(get("/v1/paciente/OTRO900101HDFXXX01/estudio").header("Authorization", token(Perfil.PACIENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unPacienteNoVeLaListaGeneralDeEstudios() throws Exception {
        mvc.perform(get("/v1/estudio").header("Authorization", token(Perfil.PACIENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void laFechaParaRecogerEsObligatoria() throws Exception {
        mvc.perform(post("/v1/estudio/1/realizacion").header("Authorization", token(Perfil.DOCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasKey("fDisponible")));
    }

    private String curacion() {
        return "{\"conceptos\": [{\"idServicio\": 1, \"cantidad\": 1}]}";
    }

    private String token(Perfil perfil) {
        Sesion s = switch (perfil) {
            case PACIENTE -> new Sesion(1, perfil, "Juan Pérez López", "ABCD010101HDFXXX01", null, null);
            case DOCTOR -> new Sesion(2, perfil, "Doctor", null, 2, "1234567");
            default -> new Sesion(3, perfil, "Empleado", null, 3, null);
        };
        return "Bearer " + tokenService.emitir(s).token();
    }

    private void servicio(String nombre, String tipo, String precio) {
        TipoServicio t = new TipoServicio();
        t.setTipoServicio(tipo);
        entityManager.persist(t);
        Servicio s = new Servicio();
        s.setIdTipoServicio(t);
        s.setNombre(nombre);
        s.setPrecio(new BigDecimal(precio));
        servicioRepository.save(s);
    }
}
