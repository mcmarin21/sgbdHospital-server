package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEmpleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.AltaDoctorRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoAccionResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reglas de la administración de empleados (RF 1.2.8.3). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmpleadoAdminServiceTest {

    @Mock EmpleadoRepository empleadoRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock RecepcionistaRepository recepcionistaRepository;
    @Mock EspecialidadRepository especialidadRepository;
    @Mock ConsultorioRepository consultorioRepository;
    @Mock NotificacionService notificacionService;
    @Mock PacienteRepository pacienteRepository;
    @InjectMocks EmpleadoAdminService service;

    @BeforeEach
    void datos() {
        Empleado doctor = new Empleado();
        doctor.setId(4);
        doctor.setActivo(true);
        doctor.setTipoEmpleado(TipoEmpleado.DOCTOR);
        when(empleadoRepository.findById(4)).thenReturn(Optional.of(doctor));
        when(empleadoRepository.vista(anyInt())).thenReturn(Optional.of(mock(EmpleadoRepository.EmpleadoVista.class)));
    }

    @Test
    void elAdministradorNoSeDaDeBajaASiMismo() {
        assertThatThrownBy(() -> service.darDeBaja(21, 21)).isInstanceOf(OperacionNoPermitidaException.class);
        verify(empleadoRepository, never()).darDeBaja(anyInt());
    }

    @Test
    void bajaDeDoctorAvisaACadaPacienteCancelado() {
        CitaRepository.CitaCanceladaDoctor a = mock(CitaRepository.CitaCanceladaDoctor.class);
        CitaRepository.CitaCanceladaDoctor b = mock(CitaRepository.CitaCanceladaDoctor.class);
        when(empleadoRepository.darDeBaja(4)).thenReturn(List.of(a, b));

        EmpleadoAccionResponse r = service.darDeBaja(4, 21);

        assertThat(r.citasCanceladas()).hasSize(2);
        verify(notificacionService).canceladaPorDoctor(a);
        verify(notificacionService).canceladaPorDoctor(b);
    }

    @Test
    void cambioAlMismoTurnoSeRechaza() {
        when(empleadoRepository.turnoDe(4)).thenReturn("M");

        assertThatThrownBy(() -> service.cambiarTurno(4, Turno.MATUTINO))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(empleadoRepository, never()).cambiarTurno(anyInt(), anyString());
    }

    @Test
    void cambioDeTurnoConConsultorioOcupadoSeRechaza() {
        when(empleadoRepository.turnoDe(4)).thenReturn("M");
        var doctor = new com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor();
        var consultorio = new com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Consultorio();
        consultorio.setId(4);
        doctor.setIdConsultorio(consultorio);
        when(doctorRepository.findByIdEmpleado_Id(4)).thenReturn(Optional.of(doctor));
        when(doctorRepository.consultorioOcupado(4, "V", 4)).thenReturn(true);

        assertThatThrownBy(() -> service.cambiarTurno(4, Turno.VESPERTINO))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(empleadoRepository, never()).cambiarTurno(anyInt(), anyString());
    }

    @Test
    void altaDeDoctorConCedulaRepetidaSeRechaza() {
        when(doctorRepository.existsById("8564321")).thenReturn(true);

        assertThatThrownBy(() -> service.altaDoctor(new AltaDoctorRequest("Ana", "Pérez", "Gil",
                "PEGA900101MDFRLN01", LocalDate.of(1990, 1, 1), "Clave2026x", Turno.MATUTINO, "8564321", 1, 1)))
                .isInstanceOf(RecursoDuplicadoException.class);
    }

    @Test
    void unPacienteNoPuedeSerEmpleado() {
        when(pacienteRepository.esPacienteActivo("PEGA900101MDFRLN01")).thenReturn(true);

        assertThatThrownBy(() -> service.altaDoctor(new AltaDoctorRequest("Ana", "Pérez", "Gil",
                "PEGA900101MDFRLN01", LocalDate.of(1990, 1, 1), "Clave2026x", Turno.MATUTINO, "1234567", 1, 1)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("paciente");
    }
}
