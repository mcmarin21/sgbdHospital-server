package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CitaCanceladaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmergenciaResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.EmpleadoAccionResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ResolucionCambioResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SolicitudCambioRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.SolicitudCambioResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacacionesRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacacionesResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Reglas de las solicitudes de los empleados (RF 1.2.8): vacaciones, emergencias y cambios de datos. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SolicitudServiceTest {

    private static final int ID_DOCTOR = 4;
    private static final String CEDULA = "8564321";

    @Mock SolCambioDatosRepository solCambioDatosRepository;
    @Mock SolDiasInhabileRepository solDiasInhabileRepository;
    @Mock SolEmergenciaRepository solEmergenciaRepository;
    @Mock EmpleadoRepository empleadoRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock RecepcionistaRepository recepcionistaRepository;
    @Mock EspecialidadRepository especialidadRepository;
    @Mock ConsultorioRepository consultorioRepository;
    @Mock CitaRepository citaRepository;
    @Mock EmpleadoAdminService empleadoAdminService;
    @Mock CitaService citaService;
    @Mock EntityManager entityManager;
    @InjectMocks SolicitudService solicitudService;

    private Empleado empleado;

    @BeforeEach
    void datos() {
        Usuario u = new Usuario();
        u.setNombre("Miguel");
        u.setApePat("Herrera");
        u.setApeMat("Ríos");
        empleado = new Empleado();
        empleado.setId(ID_DOCTOR);
        empleado.setIdUsuario(u);
        empleado.setActivo(true);
        empleado.setTipoEmpleado(TipoEmpleado.DOCTOR);
        Doctor doctor = new Doctor();
        doctor.setCedulaProfesional(CEDULA);
        doctor.setIdEmpleado(empleado);

        when(empleadoRepository.findById(ID_DOCTOR)).thenReturn(Optional.of(empleado));
        when(doctorRepository.findByIdEmpleado_Id(ID_DOCTOR)).thenReturn(Optional.of(doctor));
        when(solDiasInhabileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(solEmergenciaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    // ---------- Vacaciones ----------

    @Test
    void vacacionesConMenosDeUnMesSeRechazan() {
        LocalDate inicio = LocalDate.now().plusDays(20);
        assertThatThrownBy(() -> solicitudService.solicitarVacaciones(ID_DOCTOR,
                new VacacionesRequest(inicio, inicio.plusDays(5))))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("1 mes");
    }

    @Test
    void vacacionesConMasDeCincoMesesSeRechazan() {
        LocalDate inicio = LocalDate.now().plusMonths(5).plusDays(1);
        assertThatThrownBy(() -> solicitudService.solicitarVacaciones(ID_DOCTOR,
                new VacacionesRequest(inicio, inicio.plusDays(5))))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void vacacionesConCitasPendientesSeRechazan() {
        LocalDate inicio = LocalDate.now().plusMonths(2);
        when(citaRepository.doctorTieneCitasEntre(eq(CEDULA), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> solicitudService.solicitarVacaciones(ID_DOCTOR,
                new VacacionesRequest(inicio, inicio.plusDays(5))))
                .hasMessageContaining("citas pendientes");
    }

    @Test
    void vacacionesValidasQuedanPendientes() {
        LocalDate inicio = LocalDate.now().plusMonths(2);

        VacacionesResponse r = solicitudService.solicitarVacaciones(ID_DOCTOR,
                new VacacionesRequest(inicio, inicio.plusDays(5)));

        assertThat(r.estado()).isEqualTo("Pendiente");
    }

    @Test
    void aprobarVacacionesConCitasAgendadasMientrasTantoFalla() {
        SolDiasInhabile s = new SolDiasInhabile();
        s.setId(1);
        s.setIdEmpleado(empleado);
        s.setEstado('P');
        s.setFInicio(LocalDate.now().plusMonths(2));
        s.setFFin(LocalDate.now().plusMonths(2).plusDays(3));
        when(solDiasInhabileRepository.findById(1)).thenReturn(Optional.of(s));
        when(citaRepository.doctorTieneCitasEntre(eq(CEDULA), any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> solicitudService.resolverVacaciones(1, true))
                .isInstanceOf(OperacionNoPermitidaException.class);
        assertThat(s.getEstado()).isEqualTo('P');
    }

    // ---------- Emergencias ----------

    @Test
    void emergenciaAprobadaCancelaLasCitasDeHoy() {
        SolEmergencia s = emergencia(LocalDate.now());
        List<CitaCanceladaResponse> canceladas = List.of(new CitaCanceladaResponse(11, null, null, null, null, null));
        when(citaService.emergenciaDoctor(CEDULA)).thenReturn(canceladas);

        EmergenciaResponse r = solicitudService.resolverEmergencia(1, true, 11);

        assertThat(r.estado()).isEqualTo("Aprobada");
        assertThat(r.citasCanceladas()).hasSize(1);
        verify(citaService).emergenciaDoctor(CEDULA);
    }

    @Test
    void emergenciaRechazadaNoCancelaCitas() {
        emergencia(LocalDate.now());

        EmergenciaResponse r = solicitudService.resolverEmergencia(1, false, 11);

        assertThat(r.estado()).isEqualTo("Rechazada");
        verify(citaService, never()).emergenciaDoctor(anyString());
    }

    @Test
    void emergenciaDeOtroDiaNoSeAprueba() {
        emergencia(LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> solicitudService.resolverEmergencia(1, true, 11))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(citaService, never()).emergenciaDoctor(anyString());
    }

    @Test
    void soloUnaEmergenciaPorDia() {
        when(solEmergenciaRepository.existsByIdEmpleado_IdAndFechaAndEstadoIn(eq(ID_DOCTOR), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> solicitudService.notificarEmergencia(ID_DOCTOR, "Accidente"))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    // ---------- Cambios de datos ----------

    @Test
    void doctorNoPideCambioDeVentanilla() {
        assertThatThrownBy(() -> solicitudService.solicitarCambio(ID_DOCTOR,
                new SolicitudCambioRequest(null, null, null, null, null, null, null, null, 3, null)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void noSeApruebaCambioDeEspecialidadConCitasPendientes() {
        SolCambioDatos s = new SolCambioDatos();
        s.setId(1);
        s.setIdEmpleado(empleado);
        s.setCampo("especialidad");
        s.setValorNuevo("2");
        s.setEstado('P');
        when(solCambioDatosRepository.findById(1)).thenReturn(Optional.of(s));
        when(citaRepository.existsByCedulaProfesional_CedulaProfesionalAndIdEstadoCita_EstadoIn(eq(CEDULA), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> solicitudService.resolverCambio(1, true, 21))
                .isInstanceOf(OperacionNoPermitidaException.class);
        verify(solCambioDatosRepository, never()).aplicar(anyInt(), anyInt());
    }

    @Test
    void elEmpleadoPideCambioDeTurno() {
        when(empleadoRepository.turnoDe(ID_DOCTOR)).thenReturn("M");
        when(solCambioDatosRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        List<SolicitudCambioResponse> r = solicitudService.solicitarCambio(ID_DOCTOR,
                new SolicitudCambioRequest(null, null, null, null, null, null, null, null, null, Turno.VESPERTINO));

        assertThat(r).singleElement().satisfies(sol -> {
            assertThat(sol.campo()).isEqualTo("turno");
            assertThat(sol.valorNuevo()).isEqualTo("V");
        });
    }

    @Test
    void noSePideElTurnoQueYaTiene() {
        when(empleadoRepository.turnoDe(ID_DOCTOR)).thenReturn("M");

        assertThatThrownBy(() -> solicitudService.solicitarCambio(ID_DOCTOR,
                new SolicitudCambioRequest(null, null, null, null, null, null, null, null, null, Turno.MATUTINO)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("matutino");
    }

    @Test
    void alAprobarElTurnoSeCambiaYSeRegresanLasCitasCanceladas() {
        SolCambioDatos s = new SolCambioDatos();
        s.setId(1);
        s.setIdEmpleado(empleado);
        s.setCampo("turno");
        s.setValorNuevo("V");
        s.setEstado('P');
        when(solCambioDatosRepository.findById(1)).thenReturn(Optional.of(s));
        CitaCanceladaResponse cita = new CitaCanceladaResponse(9, LocalDateTime.now().plusDays(2), "HERJ851120HDFRMS08",
                "José Luis Hernández", "Oftalmología", new BigDecimal("350.00"));
        when(empleadoAdminService.cambiarTurno(ID_DOCTOR, Turno.VESPERTINO))
                .thenReturn(new EmpleadoAccionResponse(null, List.of(cita)));
        when(empleadoRepository.getReferenceById(21)).thenReturn(new Empleado());

        ResolucionCambioResponse r = solicitudService.resolverCambio(1, true, 21);

        verify(empleadoAdminService).cambiarTurno(ID_DOCTOR, Turno.VESPERTINO);
        verify(solCambioDatosRepository, never()).aplicar(anyInt(), anyInt());
        assertThat(s.getEstado()).isEqualTo('A');
        assertThat(s.getFResolucion()).isNotNull();
        assertThat(r.citasCanceladas()).containsExactly(cita);
    }

    private SolEmergencia emergencia(LocalDate fecha) {
        SolEmergencia s = new SolEmergencia();
        s.setId(1);
        s.setIdEmpleado(empleado);
        s.setFecha(fecha);
        s.setMotivo("Hospitalización de un familiar");
        s.setEstado('P');
        when(solEmergenciaRepository.findById(1)).thenReturn(Optional.of(s));
        return s;
    }
}
