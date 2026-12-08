package com.gitlab.mcmarin21.sgbdhospital.presentation.controller;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Alergia;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.MotivoBaja;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoAlergia;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEnfermedadc;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoSangre;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.AlergiaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.MotivoBajaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoAlergiaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoEnfermedadcRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TipoSangreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.jayway.jsonpath.JsonPath;

import java.util.List;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
    @MockitoSpyBean EmpleadoRepository empleadoRepository;
    @Autowired MotivoBajaRepository motivoBajaRepository;
    @Autowired AlergiaRepository alergiaRepository;
    @Autowired TipoAlergiaRepository tipoAlergiaRepository;
    @Autowired TipoEnfermedadcRepository tipoEnfermedadcRepository;

    @BeforeEach
    void datosCatalogo() {
        // id autogenerado (IDENTITY): no se asigna a mano.
        TipoSangre ts = new TipoSangre();
        ts.setTipo("O+");
        tipoSangreRepository.save(ts);
        for (String motivo : List.of("Baja voluntaria", "Fallecimiento")) {
            MotivoBaja m = new MotivoBaja();
            m.setMotivo(motivo);
            motivoBajaRepository.save(m);
        }
        TipoAlergia medicamento = tipoAlergia("Medicamento");
        tipoAlergia("Otra");
        Alergia penicilina = new Alergia();
        penicilina.setAlergia("Penicilina");
        penicilina.setIdTipoAlergia(medicamento);
        alergiaRepository.save(penicilina);
        for (String tipo : List.of("Respiratoria", "Otra")) {
            TipoEnfermedadc t = new TipoEnfermedadc();
            t.setTipo(tipo);
            tipoEnfermedadcRepository.save(t);
        }
    }

    private TipoAlergia tipoAlergia(String tipo) {
        TipoAlergia t = new TipoAlergia();
        t.setTipo(tipo);
        return tipoAlergiaRepository.save(t);
    }

    private void registrar() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated());
    }

    /** Inicia sesión y regresa el valor para el encabezado Authorization. */
    private String sesion(String curp, String contrasena) throws Exception {
        String json = mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"" + curp + "\",\"contrasena\":\"" + contrasena + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(json, "$.data.token");
    }

    private String sesion() throws Exception {
        return sesion("ABCD010101HDFXXX01", "secreta123");
    }

    @Test
    void registraPaciente() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.mensaje").value("Paciente registrado"))
                .andExpect(jsonPath("$.data").doesNotExist());

        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", sesion()))
                .andExpect(jsonPath("$.data.curp").value("ABCD010101HDFXXX01"))
                .andExpect(jsonPath("$.data.correo").value("juan@correo.com"))
                .andExpect(jsonPath("$.data.tipoSangre").value("O+"))
                .andExpect(jsonPath("$.data.idUsuario").isNumber())
                .andExpect(jsonPath("$.data.direccion.codigoP").value("07738"))
                .andExpect(jsonPath("$.data.idMotivoBaja").doesNotExist())
                .andExpect(jsonPath("$.data", not(hasKey("contrasena"))));
    }

    @Test
    void rechazaRegistroDuplicado() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict());
    }

    @Test
    void unEmpleadoNoPuedeRegistrarseComoPaciente() throws Exception {
        org.mockito.Mockito.doReturn(true).when(empleadoRepository)
                .existsByCurpEmplIgnoreCaseAndActivoTrue(org.mockito.ArgumentMatchers.anyString());

        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("empleado")));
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
    void elMensajeDeValidacionDiceQueCampoFallo() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("secreta123", "secretas1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.startsWith("Datos inválidos: contrasena: ")));
    }

    @Test
    void rechazaFechaDeNacimientoDeHaceMasDe120Anios() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("2001-01-01", "1800-01-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.fNac").value("no puede ser de hace 120 años o más"));
    }

    @Test
    void loginCorrecto() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"abcd010101hdfxxx01\",\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.curp").value("ABCD010101HDFXXX01"))
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void loginContrasenaIncorrecta() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ABCD010101HDFXXX01\",\"contrasena\":\"otra\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value(true))
                .andExpect(jsonPath("$.mensaje").isString());
    }

    @Test
    void loginUsuarioInexistente() throws Exception {
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ZZZZ010101HDFXXX01\",\"contrasena\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Consultar, actualizar y darse de baja ----------

    @Test
    void consultaSusDatos() throws Exception {
        registrar();
        mvc.perform(get("/v1/paciente/abcd010101hdfxxx01").header("Authorization", sesion()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false))
                .andExpect(jsonPath("$.data.curp").value("ABCD010101HDFXXX01"))
                .andExpect(jsonPath("$.data.alergias").isArray())
                .andExpect(jsonPath("$.data.alergias.length()").value(0))
                .andExpect(jsonPath("$.data.actualizacionPendiente").value(false))
                .andExpect(jsonPath("$.data", not(hasKey("contrasena"))));
    }

    @Test
    void sinSesionNoPuedeConsultar() throws Exception {
        registrar();
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", "Bearer no.es.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pacienteNoPuedeVerDatosDeOtro() throws Exception {
        registrar();
        mvc.perform(get("/v1/paciente/ZZZZ010101HDFXXX01").header("Authorization", sesion()))
                .andExpect(status().isForbidden());
    }

    @Test
    void actualizaSoloLoQueSeManda() throws Exception {
        registrar();
        String token = sesion();
        mvc.perform(patch("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"telefono\":\"5599998888\",\"direccion\":{\"codigoP\":\"01000\",\"calle\":\"Reforma\","
                                + "\"numExt\":\"10\",\"localidad\":\"Centro\",\"municipio\":\"Cuauhtémoc\",\"entidadFed\":\"CDMX\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Datos actualizados"))
                .andExpect(jsonPath("$.data").doesNotExist());
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token))
                .andExpect(jsonPath("$.data.telefono").value("5599998888"))
                .andExpect(jsonPath("$.data.correo").value("juan@correo.com"))
                .andExpect(jsonPath("$.data.direccion.calle").value("Reforma"));
    }

    @Test
    void elCorreoSePuedeRepetirEntrePacientes() throws Exception {
        // Un menor se registra con el correo de su papá, y el papá también puede registrarse con él
        registrar();
        String token = sesion();
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("ABCD010101HDFXXX01", "EFGH020202HDFXXX02")))
                .andExpect(status().isCreated());
        mvc.perform(patch("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"Juan@Correo.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void mayorDeEdadConTutorDejaDeTenerloAlActualizarCorreoYTelefono() throws Exception {
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("\"contrasena\"", "\"tutor\": \"María Pérez\", \"contrasena\"")))
                .andExpect(status().isCreated());
        String token = sesion();
        String paciente = "/v1/paciente/ABCD010101HDFXXX01";
        mvc.perform(get(paciente).header("Authorization", token))
                .andExpect(jsonPath("$.data.actualizacionPendiente").value(true));

        mvc.perform(patch("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"juan.propio@correo.com\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(paciente).header("Authorization", token))
                .andExpect(jsonPath("$.data.actualizacionPendiente").value(true));

        mvc.perform(patch("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"juan.propio@correo.com\",\"telefono\":\"5511110000\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(paciente).header("Authorization", token))
                .andExpect(jsonPath("$.data.tutor").doesNotExist())
                .andExpect(jsonPath("$.data.actualizacionPendiente").value(false));
    }

    // ---------- Agregar y quitar alergias y enfermedades una por una ----------

    @Test
    void agregaUnaAlergiaDelCatalogoPorNombre() throws Exception {
        registrar();
        long enCatalogo = alergiaRepository.count();

        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"  penicilina \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Penicilina"))
                .andExpect(jsonPath("$.data[0].tipo").value("Medicamento"));
        org.assertj.core.api.Assertions.assertThat(alergiaRepository.count()).isEqualTo(enCatalogo);
    }

    @Test
    void unaAlergiaNuevaSinTipoSeAgregaAlCatalogoComoOtra() throws Exception {
        registrar();

        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"polen de olivo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Polen de olivo"))
                .andExpect(jsonPath("$.data[0].tipo").value("Otra"));
        mvc.perform(get("/v1/alergia"))
                .andExpect(jsonPath("$.data[*].nombre", org.hamcrest.Matchers.hasItem("Polen de olivo")));
    }

    @Test
    void agregarDosVecesLaMismaAlergiaNoLaRepite() throws Exception {
        registrar();
        String token = sesion();
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"Penicilina\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.length()").value(1));
        }
    }

    @Test
    void unTipoDeAlergiaInexistenteSeRechaza() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"Látex\", \"tipo\": \"Planeta\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("Planeta")));
    }

    @Test
    void unaAlergiaSinNombreSeRechaza() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores", hasKey("nombre")));
    }

    @Test
    void quitaUnaAlergia() throws Exception {
        registrar();
        String token = sesion();
        String json = mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/alergia").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"Penicilina\"}"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(json, "$.data[0].id");

        mvc.perform(delete("/v1/paciente/ABCD010101HDFXXX01/alergia/" + id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Alergia quitada"));
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token))
                .andExpect(jsonPath("$.data.alergias.length()").value(0));
        // Quitar una que ya no tiene no falla
        mvc.perform(delete("/v1/paciente/ABCD010101HDFXXX01/alergia/" + id).header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void unPacienteNoAgregaAlergiasAOtro() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/EFGH020202HDFXXX02/alergia").header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"Penicilina\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void agregaYQuitaUnaEnfermedadCronicaNuevaConSuTipo() throws Exception {
        registrar();
        String token = sesion();
        String json = mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/enfermedad-cronica").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nombre\": \"EPOC\", \"tipo\": \"respiratoria\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("EPOC"))
                .andExpect(jsonPath("$.data[0].tipo").value("Respiratoria"))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(json, "$.data[0].id");

        mvc.perform(delete("/v1/paciente/ABCD010101HDFXXX01/enfermedad-cronica/" + id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Enfermedad crónica quitada"));
        mvc.perform(get("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token))
                .andExpect(jsonPath("$.data.enfermedadesCronicas.length()").value(0));
        mvc.perform(get("/v1/tipo-enfermedad-cronica"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].nombre", org.hamcrest.Matchers.hasItem("Otra")));
    }

    @Test
    void rechazaAlergiaInexistente() throws Exception {
        registrar();
        String token = sesion();
        mvc.perform(patch("/v1/paciente/ABCD010101HDFXXX01").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alergias\":[999]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("999")));
    }

    @Test
    void bajaVoluntariaYReRegistro() throws Exception {
        registrar();
        String token = sesion();
        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/baja").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasena\":\"otra\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/baja").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Cuenta dada de baja"));

        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ABCD010101HDFXXX01\",\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isUnauthorized());

        // RF 1.2.1: quien se dio de baja él mismo sí puede volver a registrarse
        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTRO.replace("secreta123", "nueva4567")))
                .andExpect(status().isCreated());
        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ABCD010101HDFXXX01\",\"contrasena\":\"nueva4567\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void dadoDeBajaPorAdministracionNoPuedeVolverARegistrarse() throws Exception {
        registrar();
        Paciente p = pacienteRepository.findById("ABCD010101HDFXXX01").orElseThrow();
        p.setFBaja(java.time.LocalDate.now());
        p.setIdMotivoBaja(motivoBajaRepository.findByMotivoIgnoreCase("Fallecimiento").orElseThrow());
        pacienteRepository.save(p);

        mvc.perform(post("/v1/paciente").contentType(MediaType.APPLICATION_JSON).content(REGISTRO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(org.hamcrest.Matchers.containsString("administración")));
    }

    // ---------- Cambio de contraseña ----------

    private org.springframework.test.web.servlet.ResultActions cambiarContrasena(String sesion, String actual, String nueva)
            throws Exception {
        return mvc.perform(post("/v1/paciente/ABCD010101HDFXXX01/contrasena")
                .header("Authorization", sesion)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"contrasenaActual\":\"" + actual + "\",\"contrasenaNueva\":\"" + nueva + "\"}"));
    }

    @Test
    void cambiaSuContrasenaYEntraConLaNueva() throws Exception {
        registrar();
        cambiarContrasena(sesion(), "secreta123", "nueva4567")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.error").value(false));

        mvc.perform(post("/v1/paciente/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"curp\":\"ABCD010101HDFXXX01\",\"contrasena\":\"secreta123\"}"))
                .andExpect(status().isUnauthorized());
        sesion("ABCD010101HDFXXX01", "nueva4567");
    }

    @Test
    void cambioDeContrasenaRechazaLaActualIncorrecta() throws Exception {
        registrar();
        cambiarContrasena(sesion(), "equivocada1", "nueva4567")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La contraseña actual no es correcta"));
    }

    @Test
    void cambioDeContrasenaRechazaUnaNuevaQueNoCumpleLasReglas() throws Exception {
        registrar();
        cambiarContrasena(sesion(), "secreta123", "sinnumero").andExpect(status().isBadRequest());
        cambiarContrasena(sesion(), "secreta123", "c0rta1").andExpect(status().isBadRequest());
    }

    @Test
    void cambioDeContrasenaRechazaLaMismaContrasena() throws Exception {
        registrar();
        cambiarContrasena(sesion(), "secreta123", "secreta123")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("La contraseña nueva debe ser distinta de la actual"));
    }

    @Test
    void pacienteNoPuedeCambiarLaContrasenaDeOtro() throws Exception {
        registrar();
        mvc.perform(post("/v1/paciente/ZZZZ010101HDFXXX01/contrasena")
                        .header("Authorization", sesion())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contrasenaActual\":\"secreta123\",\"contrasenaNueva\":\"nueva4567\"}"))
                .andExpect(status().isForbidden());
    }
}
