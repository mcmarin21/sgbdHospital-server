package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Las reglas de vencimiento e inasistencia viven en Procedimientos.sql; aquí se comprueba que las
 * tareas programadas llamen a los procedimientos y avisen a cada paciente afectado.
 */
@ExtendWith(MockitoExtension.class)
class TareasProgramadasTest {

    @Mock CitaRepository citaRepository;
    @Mock LineaPagoRepository lineaPagoRepository;
    @Mock PacienteRepository pacienteRepository;
    @Mock NotificacionService notificacionService;

    @Test
    void inasistenciasAvisaACadaPaciente() {
        CitaRepository.CitaAfectada a = mock(CitaRepository.CitaAfectada.class);
        CitaRepository.CitaAfectada b = mock(CitaRepository.CitaAfectada.class);
        when(citaRepository.marcarInasistencias()).thenReturn(List.of(a, b));

        new InasistenciaService(citaRepository, notificacionService).marcarInasistencias();

        verify(notificacionService).noAcudio(a);
        verify(notificacionService).noAcudio(b);
    }

    @Test
    void vencimientoAvisaACadaPaciente() {
        LineaPagoRepository.CitaVencida v = mock(LineaPagoRepository.CitaVencida.class);
        when(lineaPagoRepository.vencerLineasPago()).thenReturn(List.of(v));

        new VencimientoPagoService(lineaPagoRepository, notificacionService).vencerPagosPendientes();

        verify(notificacionService).pagoVencido(v);
    }

    @Test
    void sinCitasVencidasNoAvisa() {
        when(lineaPagoRepository.vencerLineasPago()).thenReturn(List.of());

        new VencimientoPagoService(lineaPagoRepository, notificacionService).vencerPagosPendientes();

        verify(notificacionService, never()).pagoVencido(any());
    }

    @Test
    void mayoriaDeEdadBuscaLosQueCumplenHoy() {
        PacienteRepository.PacienteMayorDeEdad p = mock(PacienteRepository.PacienteMayorDeEdad.class);
        when(pacienteRepository.findCumplenMayoria(LocalDate.now())).thenReturn(List.of(p));

        new MayoriaEdadService(pacienteRepository, notificacionService).avisarMayoriaDeEdad();

        verify(notificacionService).mayoriaDeEdad(p);
    }
}
