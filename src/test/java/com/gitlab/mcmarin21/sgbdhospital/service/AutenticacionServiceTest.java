package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.DoctorRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.RecepcionistaRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.LoginEmpleadoRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SesionResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.CredencialesInvalidasException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.TokenService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AutenticacionServiceTest {

    private static final SecretKey LLAVE = new SecretKeySpec(
            "llave-de-pruebas-de-32-caracteres!!".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    @Mock PacienteService pacienteService;
    @Mock EmpleadoRepository empleadoRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock RecepcionistaRepository recepcionistaRepository;

    private AutenticacionService service;
    private NimbusJwtDecoder decoder;

    @BeforeEach
    void setUp() {
        TokenService tokenService = new TokenService(new NimbusJwtEncoder(new ImmutableSecret<>(LLAVE)));
        ReflectionTestUtils.setField(tokenService, "duracion", Duration.ofHours(8));
        decoder = NimbusJwtDecoder.withSecretKey(LLAVE).macAlgorithm(MacAlgorithm.HS256).build();
        service = new AutenticacionService(pacienteService, empleadoRepository, doctorRepository,
                recepcionistaRepository, tokenService);
    }

    private Empleado empleado(int id, TipoEmpleado tipo, boolean activo) {
        Usuario u = new Usuario();
        u.setId(100 + id);
        u.setContrasena("Clave2026xy");
        u.setNombre("Ana");
        u.setApePat("Ruiz");
        u.setApeMat("Mora");
        u.setTipoUsuario(TipoUsuario.EMPLEADO);
        Empleado e = new Empleado();
        e.setId(id);
        e.setIdUsuario(u);
        e.setActivo(activo);
        e.setTipoEmpleado(tipo);
        when(empleadoRepository.findById(id)).thenReturn(Optional.of(e));
        return e;
    }

    @Test
    void doctorRecibeTokenConSuCedula() {
        Empleado e = empleado(1, TipoEmpleado.DOCTOR, true);
        Especialidad esp = new Especialidad();
        esp.setNombre("Cardiología");
        Doctor d = new Doctor();
        d.setCedulaProfesional("12345678");
        d.setIdEspecialidad(esp);
        when(doctorRepository.findByIdEmpleado_Id(1)).thenReturn(Optional.of(d));

        SesionResponse r = service.loginEmpleado(new LoginEmpleadoRequest(1, "Clave2026xy"));

        assertThat(r.perfil()).isEqualTo("DOCTOR");
        assertThat(r.numeroEmpleado()).isEqualTo(1);
        assertThat(r.cedulaProfesional()).isEqualTo("12345678");
        assertThat(r.especialidad()).isEqualTo("Cardiología");
        Sesion s = Sesion.de(decoder.decode(r.token()));
        assertThat(s.perfil()).isEqualTo(Perfil.DOCTOR);
        assertThat(s.idUsuario()).isEqualTo(e.getIdUsuario().getId());
        assertThat(s.idEmpleado()).isEqualTo(1);
        assertThat(s.cedulaProfesional()).isEqualTo("12345678");
        assertThat(s.curp()).isNull();
    }

    @Test
    void recepcionistaRecibeSuVentanilla() {
        empleado(11, TipoEmpleado.RECEPCIONISTA, true);
        Recepcionista rec = new Recepcionista();
        rec.setVentanilla(3);
        when(recepcionistaRepository.findByIdEmpleado_Id(11)).thenReturn(Optional.of(rec));

        SesionResponse r = service.loginEmpleado(new LoginEmpleadoRequest(11, "Clave2026xy"));

        assertThat(r.perfil()).isEqualTo("RECEPCIONISTA");
        assertThat(r.ventanilla()).isEqualTo(3);
        assertThat(Sesion.de(decoder.decode(r.token())).perfil()).isEqualTo(Perfil.RECEPCIONISTA);
    }

    @Test
    void administrador() {
        empleado(21, TipoEmpleado.ADMINISTRADOR, true);
        SesionResponse r = service.loginEmpleado(new LoginEmpleadoRequest(21, "Clave2026xy"));
        assertThat(r.perfil()).isEqualTo("ADMINISTRADOR");
        assertThat(r.cedulaProfesional()).isNull();
    }

    @Test
    void contrasenaIncorrecta() {
        empleado(21, TipoEmpleado.ADMINISTRADOR, true);
        assertThatThrownBy(() -> service.loginEmpleado(new LoginEmpleadoRequest(21, "clave2026xy")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void empleadoInactivoNoEntra() {
        empleado(5, TipoEmpleado.DOCTOR, false);
        assertThatThrownBy(() -> service.loginEmpleado(new LoginEmpleadoRequest(5, "Clave2026xy")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void numeroDeEmpleadoInexistente() {
        when(empleadoRepository.findById(999)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loginEmpleado(new LoginEmpleadoRequest(999, "x")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
