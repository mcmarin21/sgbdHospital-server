package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.MotivoBaja;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Usuario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.MotivoBajaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.CorreccionPacienteRequest;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoDuplicadoException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** La administración corrige datos del paciente y lo da de baja (RF 1.2.8.3). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PacienteAdminServiceTest {

    private static final String CURP = "GOLM900515MDFNPR05";

    @Mock PacienteRepository pacienteRepository;
    @Mock EmpleadoRepository empleadoRepository;
    @Mock MotivoBajaRepository motivoBajaRepository;
    @Mock PacienteService pacienteService;
    @Mock EntityManager entityManager;
    @InjectMocks PacienteAdminService service;

    private Paciente paciente;

    @BeforeEach
    void datos() {
        paciente = new Paciente();
        paciente.setCurp(CURP);
        paciente.setIdUsuario(new Usuario());
        when(pacienteRepository.findById(CURP)).thenReturn(Optional.of(paciente));
    }

    @Test
    void bajaPorFallecimientoQuedaRegistrada() {
        when(motivoBajaRepository.findById(3)).thenReturn(Optional.of(motivo(3, "Fallecimiento")));

        service.darDeBaja(CURP, 3);

        assertThat(paciente.getFBaja()).isNotNull();
        assertThat(paciente.getIdMotivoBaja().getMotivo()).isEqualTo("Fallecimiento");
    }

    @Test
    void laAdministracionNoUsaElMotivoDeBajaVoluntaria() {
        when(motivoBajaRepository.findById(4)).thenReturn(Optional.of(motivo(4, "Baja voluntaria")));

        assertThatThrownBy(() -> service.darDeBaja(CURP, 4)).isInstanceOf(OperacionNoPermitidaException.class);
        assertThat(paciente.getFBaja()).isNull();
    }

    @Test
    void noCorrigeACurpDeOtroPaciente() {
        when(pacienteRepository.existsById("HERJ851120HDFRMS08")).thenReturn(true);

        assertThatThrownBy(() -> service.corregir(CURP,
                new CorreccionPacienteRequest("HERJ851120HDFRMS08", null, null, null, null)))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(pacienteRepository, never()).cambiarCurp(anyString(), anyString());
    }

    @Test
    void noCorrigeACurpDeUnEmpleado() {
        when(empleadoRepository.existsByCurpEmplIgnoreCaseAndActivoTrue("HERM800312HDFRRG04")).thenReturn(true);

        assertThatThrownBy(() -> service.corregir(CURP,
                new CorreccionPacienteRequest("HERM800312HDFRRG04", null, null, null, null)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("empleado");
        verify(pacienteRepository, never()).cambiarCurp(anyString(), anyString());
    }

    private static MotivoBaja motivo(int id, String texto) {
        MotivoBaja m = new MotivoBaja();
        m.setId(id);
        m.setMotivo(texto);
        return m;
    }
}
