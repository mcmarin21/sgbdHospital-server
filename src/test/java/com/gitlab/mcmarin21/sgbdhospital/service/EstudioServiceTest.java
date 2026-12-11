package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.OperacionNoPermitidaException;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Perfil;
import com.gitlab.mcmarin21.sgbdhospital.service.seguridad.Sesion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reglas de los estudios (RF 1.2.5.4): realización por un doctor, una entrega en 7 días hábiles, destrucción. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EstudioServiceTest {

    private static final LocalDate HOY = LocalDate.now();
    private static final Sesion DOCTOR = new Sesion(5, Perfil.DOCTOR, "Dr. Ruiz", null, 1, "10452231");
    private static final Sesion RECEPCION = new Sesion(21, Perfil.RECEPCIONISTA, "Karla", null, 11, null);

    @Mock EstudioRepository estudioRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock NotificacionService notificacionService;
    @InjectMocks EstudioService service;

    private Estudio estudio;
    private Doctor doctor;

    @BeforeEach
    void datos() {
        estudio = new Estudio();
        estudio.setId(7);
        estudio.setEstado('P');
        estudio.setFSolicitud(LocalDateTime.now().minusDays(1));
        doctor = new Doctor();
        doctor.setCedulaProfesional("10452231");
        when(estudioRepository.findById(7)).thenReturn(Optional.of(estudio));
        when(doctorRepository.findById("10452231")).thenReturn(Optional.of(doctor));
        when(estudioRepository.sumarDiasHabiles(any(), eq(7))).thenAnswer(inv -> ((LocalDate) inv.getArgument(0)).plusDays(9));
        when(estudioRepository.vista(7)).thenReturn(Optional.of(mock(EstudioRepository.EstudioVista.class)));
        when(usuarioRepository.getReferenceById(anyInt())).thenAnswer(inv -> {
            Usuario u = new Usuario();
            u.setId(inv.getArgument(0));
            return u;
        });
    }

    // ---------- Realización ----------

    @Test
    void elDoctorRegistraLaRealizacionYSeAvisaAlPaciente() {
        service.registrarRealizacion(7, HOY.plusDays(2), DOCTOR);

        assertThat(estudio.getEstado()).isEqualTo('R');
        assertThat(estudio.getCedulaProfesional()).isSameAs(doctor);
        assertThat(estudio.getFRealizacion()).isNotNull();
        assertThat(estudio.getFDisponible()).isEqualTo(HOY.plusDays(2));
        assertThat(estudio.getFLimite()).isEqualTo(HOY.plusDays(11));
        verify(estudioRepository).sumarDiasHabiles(HOY.plusDays(2), 7);
        verify(notificacionService).estudioListo(estudio);
    }

    @Test
    void laFechaLimiteSeCalculaAntesDeMarcarElEstudioComoRealizado() {
        // La consulta nativa hace que Hibernate guarde antes los cambios pendientes; si el estudio ya estuviera
        // en 'R' sin fecha límite, SQL Server lo rechazaría por CHK_estudio_datos.
        when(estudioRepository.sumarDiasHabiles(any(), eq(7))).thenAnswer(inv -> {
            assertThat(estudio.getEstado()).as("estado al calcular la fecha límite").isEqualTo('P');
            return ((LocalDate) inv.getArgument(0)).plusDays(9);
        });

        service.registrarRealizacion(7, HOY.plusDays(2), DOCTOR);

        assertThat(estudio.getFLimite()).isEqualTo(HOY.plusDays(11));
    }

    @Test
    void unEstudioYaRealizadoNoSeVuelveARegistrar() {
        estudio.setEstado('R');

        assertThatThrownBy(() -> service.registrarRealizacion(7, HOY, DOCTOR))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("ya se realizó");
        verify(notificacionService, never()).estudioListo(any());
    }

    @Test
    void laFechaParaRecogerNoPuedeSerPasada() {
        assertThatThrownBy(() -> service.registrarRealizacion(7, HOY.minusDays(1), DOCTOR))
                .isInstanceOf(OperacionNoPermitidaException.class);
    }

    @Test
    void soloUnDoctorRegistraLaRealizacion() {
        assertThatThrownBy(() -> service.registrarRealizacion(7, HOY, RECEPCION))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("doctor");
        assertThat(estudio.getEstado()).isEqualTo('P');
    }

    // ---------- Entrega ----------

    @Test
    void seEntregaDentroDelPlazo() {
        listo(HOY.minusDays(2), HOY.plusDays(5));

        service.entregar(7, 21);

        assertThat(estudio.getEstado()).isEqualTo('E');
        assertThat(estudio.getFEntrega()).isNotNull();
        assertThat(estudio.getIdUsuarioEntrega().getId()).isEqualTo(21);
    }

    @Test
    void seEntregaElUltimoDiaDelPlazo() {
        listo(HOY.minusDays(9), HOY);

        service.entregar(7, 21);

        assertThat(estudio.getEstado()).isEqualTo('E');
    }

    @Test
    void antesDeLaFechaNotificadaNoSeEntrega() {
        listo(HOY.plusDays(1), HOY.plusDays(10));

        assertThatThrownBy(() -> service.entregar(7, 21))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("a partir del");
        assertThat(estudio.getEstado()).isEqualTo('R');
    }

    @Test
    void despuesDelPlazoSeMarcaDestruido() {
        listo(HOY.minusDays(12), HOY.minusDays(1));

        assertThatThrownBy(() -> service.entregar(7, 21))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("destruido");
        assertThat(estudio.getEstado()).isEqualTo('D');
        assertThat(estudio.getFDestruccion()).isNotNull();
        verify(estudioRepository).saveAndFlush(estudio);
    }

    @Test
    void soloSeEntregaUnaVez() {
        listo(HOY.minusDays(2), HOY.plusDays(5));
        estudio.setEstado('E');

        assertThatThrownBy(() -> service.entregar(7, 21))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("una vez");
    }

    @Test
    void unEstudioPorRealizarNoSeEntrega() {
        assertThatThrownBy(() -> service.entregar(7, 21))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("todavía no se realiza");
    }

    @Test
    void unEstudioDestruidoNoSeEntrega() {
        listo(HOY.minusDays(12), HOY.minusDays(1));
        estudio.setEstado('D');

        assertThatThrownBy(() -> service.entregar(7, 21))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("se destruyeron");
    }

    // ---------- Consultas y tarea ----------

    @Test
    void sinEstadoSeListanLosAbiertos() {
        service.buscar(null, null);

        verify(estudioRepository).buscar(List.of("P", "R"), "");
    }

    @Test
    void laTareaUsaElProcedimientoDeDestruccion() {
        when(estudioRepository.destruirVencidos()).thenReturn(2);

        service.destruirVencidos();

        verify(estudioRepository).destruirVencidos();
    }

    private void listo(LocalDate disponible, LocalDate limite) {
        estudio.setEstado('R');
        estudio.setCedulaProfesional(doctor);
        estudio.setFRealizacion(LocalDateTime.now().minusDays(3));
        estudio.setFDisponible(disponible);
        estudio.setFLimite(limite);
    }
}
