package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.HistorialMedico;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.BitacoraEstatusCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.BitacoraHistorialCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.HistorialMedicoRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionHistorialRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.ActualizacionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CatalogoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.HistorialMedicoResponse;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.PacienteResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.AccesoDenegadoException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HistorialYBitacoraServiceTest {

    private static final String CURP = "GOLM900515MDFNPR05";
    private static final String CEDULA = "10452231";
    private static final Sesion DOCTOR = new Sesion(11, Perfil.DOCTOR, "Dr", null, 1, CEDULA);
    private static final Sesion ADMIN = new Sesion(31, Perfil.ADMINISTRADOR, "Admin", null, 21, null);

    @Mock HistorialMedicoRepository historialMedicoRepository;
    @Mock CitaRepository citaRepository;
    @Mock PacienteService pacienteService;
    @Mock BitacoraEstatusCitaRepository estatusRepository;
    @Mock BitacoraHistorialCitaRepository historialCitaRepository;

    private HistorialMedicoService historialService;
    private BitacoraService bitacoraService;
    private HistorialMedico historial;

    @BeforeEach
    void setUp() {
        historialService = new HistorialMedicoService(historialMedicoRepository, citaRepository, pacienteService);
        bitacoraService = new BitacoraService(estatusRepository, historialCitaRepository, historialMedicoRepository);

        historial = new HistorialMedico();
        historial.setId(1);
        historial.setCurp(CURP);
        when(historialMedicoRepository.findByCurp(CURP)).thenReturn(Optional.of(historial));

        HistorialMedicoRepository.Historial fila = mock(HistorialMedicoRepository.Historial.class);
        when(fila.getIdHistorial()).thenReturn(1);
        when(fila.getCurp()).thenReturn(CURP);
        when(fila.getTipoSangre()).thenReturn("O+");
        when(historialMedicoRepository.findHistorial(CURP)).thenReturn(Optional.of(fila));

        PacienteResponse paciente = mock(PacienteResponse.class);
        when(paciente.alergias()).thenReturn(List.of(new CatalogoResponse(1, "Penicilina", "Medicamento")));
        when(paciente.enfermedadesCronicas()).thenReturn(List.of());
        when(pacienteService.consultar(CURP)).thenReturn(paciente);
        when(pacienteService.actualizar(eq(CURP), any())).thenReturn(paciente);
    }

    // ---------- Historial médico ----------

    @Test
    void doctorQueNoAtiendeAlPacienteNoVeSuHistorial() {
        when(historialMedicoRepository.doctorAtiendePaciente(CEDULA, CURP)).thenReturn(false);
        assertThatThrownBy(() -> historialService.consultar(DOCTOR, CURP))
                .isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void doctorQueAtiendeVeHistorialConAlergiasDelPerfil() {
        when(historialMedicoRepository.doctorAtiendePaciente(CEDULA, CURP)).thenReturn(true);
        HistorialMedicoResponse r = historialService.consultar(DOCTOR, "golm900515mdfnpr05");
        assertThat(r.idHistorial()).isEqualTo(1);
        assertThat(r.tipoSangre()).isEqualTo("O+");
        assertThat(r.alergias()).extracting(CatalogoResponse::nombre).containsExactly("Penicilina");
    }

    @Test
    void soloElDoctorEnConsultaActualizaElHistorial() {
        when(citaRepository.existsByCedulaProfesional_CedulaProfesionalAndCurp_CurpAndIdEstadoCita_Estado(
                CEDULA, CURP, EstadosCita.EN_ATENCION)).thenReturn(false);
        assertThatThrownBy(() -> historialService.actualizar(DOCTOR, CURP,
                new ActualizacionHistorialRequest("Asma", null, null, null, null, null)))
                .isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void actualizaPesoYPadecimientosSinTocarElPerfil() {
        when(citaRepository.existsByCedulaProfesional_CedulaProfesionalAndCurp_CurpAndIdEstadoCita_Estado(
                CEDULA, CURP, EstadosCita.EN_ATENCION)).thenReturn(true);

        historialService.actualizar(DOCTOR, CURP, new ActualizacionHistorialRequest(
                "  Asma infantil ", new BigDecimal("70.50"), new BigDecimal("170.00"), null, null, null));

        assertThat(historial.getPadecimientosPrevios()).isEqualTo("Asma infantil");
        assertThat(historial.getPeso()).isEqualByComparingTo("70.50");
        assertThat(historial.getEstatura()).isEqualByComparingTo("170.00");
        assertThat(historial.getFActualizacion()).isNotNull();
        verify(pacienteService, never()).actualizar(anyString(), any());
    }

    @Test
    void alergiasYTipoDeSangreSeGuardanEnElPerfil() {
        when(citaRepository.existsByCedulaProfesional_CedulaProfesionalAndCurp_CurpAndIdEstadoCita_Estado(
                CEDULA, CURP, EstadosCita.EN_ATENCION)).thenReturn(true);

        historialService.actualizar(DOCTOR, CURP,
                new ActualizacionHistorialRequest(null, null, null, "A+", List.of(2, 3), null));

        ArgumentCaptor<ActualizacionPacienteRequest> req = ArgumentCaptor.forClass(ActualizacionPacienteRequest.class);
        verify(pacienteService).actualizar(eq(CURP), req.capture());
        assertThat(req.getValue().tipoSangre()).isEqualTo("A+");
        assertThat(req.getValue().alergias()).containsExactly(2, 3);
        assertThat(req.getValue().correo()).isNull();
        assertThat(req.getValue().telefono()).isNull();
    }

    // ---------- Bitácoras ----------

    @Test
    void doctorNoConsultaBitacoraDePacienteAjeno() {
        when(historialMedicoRepository.doctorAtiendePaciente(CEDULA, CURP)).thenReturn(false);
        assertThatThrownBy(() -> bitacoraService.historialCitas(DOCTOR, CURP, null, null, null))
                .isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void doctorSinCurpSoloVeASusPacientes() {
        bitacoraService.historialCitas(DOCTOR, null, null, null, null);
        verify(historialCitaRepository).buscar(eq(""), eq(""), any(), any(), eq(CEDULA));
    }

    @Test
    void administradorVeTodo() {
        bitacoraService.historialCitas(ADMIN, "golm900515mdfnpr05", null, null, null);
        verify(historialCitaRepository).buscar(eq(CURP), eq(""), any(), any(), eq(""));
    }

    @Test
    void rangoDeFechasInvertido() {
        assertThatThrownBy(() -> bitacoraService.estatusCita(null, null,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }
}
