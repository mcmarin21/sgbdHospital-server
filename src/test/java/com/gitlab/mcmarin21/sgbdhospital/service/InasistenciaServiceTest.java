package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Regla 1.2.2: a los 16 minutos sin pasar a atención, la cita pagada queda como "No acudió". */
@ExtendWith(MockitoExtension.class)
class InasistenciaServiceTest {

    @Mock CitaRepository citaRepository;
    @Mock EstadoCitaRepository estadoCitaRepository;
    @InjectMocks InasistenciaService inasistenciaService;

    @Test
    void marcaComoNoAcudioLasPagadasConMasDe16Minutos() {
        Cita cita = new Cita();
        cita.setIdEstadoCita(estado(EstadosCita.PAGADA));

        ArgumentCaptor<Timestamp> limite = ArgumentCaptor.forClass(Timestamp.class);
        when(citaRepository.findByIdEstadoCita_EstadoAndFechaLessThanEqual(eq(EstadosCita.PAGADA), limite.capture()))
                .thenReturn(List.of(cita));
        when(estadoCitaRepository.findByEstadoIgnoreCase(EstadosCita.NO_ACUDIO))
                .thenReturn(Optional.of(estado(EstadosCita.NO_ACUDIO)));

        LocalDateTime antes = LocalDateTime.now();
        inasistenciaService.marcarInasistencias();

        assertThat(cita.getIdEstadoCita().getEstado()).isEqualTo(EstadosCita.NO_ACUDIO);
        Duration atras = Duration.between(limite.getValue().toLocalDateTime(), antes);
        assertThat(atras).isBetween(Duration.ofMinutes(16).minusSeconds(5), Duration.ofMinutes(16).plusSeconds(1));
    }

    @Test
    void sinCitasNoBuscaElEstado() {
        when(citaRepository.findByIdEstadoCita_EstadoAndFechaLessThanEqual(eq(EstadosCita.PAGADA), any()))
                .thenReturn(List.of());

        inasistenciaService.marcarInasistencias();

        verify(estadoCitaRepository, never()).findByEstadoIgnoreCase(any());
    }

    private static EstadoCita estado(String nombre) {
        EstadoCita e = new EstadoCita();
        e.setEstado(nombre);
        return e;
    }
}
