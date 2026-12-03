package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Las reglas de vencimiento e inasistencia viven en Procedimientos.sql; aquí solo se comprueba
 * que las tareas programadas llamen a los procedimientos. Su efecto se prueba contra SQL Server.
 */
@ExtendWith(MockitoExtension.class)
class TareasProgramadasTest {

    @Mock CitaRepository citaRepository;
    @Mock LineaPagoRepository lineaPagoRepository;

    @Test
    void inasistenciasEjecutaElProcedimiento() {
        when(citaRepository.marcarInasistencias()).thenReturn(2);

        new InasistenciaService(citaRepository).marcarInasistencias();

        verify(citaRepository).marcarInasistencias();
    }

    @Test
    void vencimientoEjecutaElProcedimiento() {
        when(lineaPagoRepository.vencerLineasPago()).thenReturn(0);

        new VencimientoPagoService(lineaPagoRepository).vencerPagosPendientes();

        verify(lineaPagoRepository).vencerLineasPago();
    }

    @Test
    void toleraQueElProcedimientoNoDevuelvaConteo() {
        when(lineaPagoRepository.vencerLineasPago()).thenReturn(null);

        assertThatCode(() -> new VencimientoPagoService(lineaPagoRepository).vencerPagosPendientes())
                .doesNotThrowAnyException();
    }
}
