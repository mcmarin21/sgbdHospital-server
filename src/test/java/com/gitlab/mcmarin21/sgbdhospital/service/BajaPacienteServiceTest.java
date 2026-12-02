package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.*;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.*;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/** Regla 1.2.1: baja automática al acumular 5 citas canceladas por falta de pago, sin devolución. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BajaPacienteServiceTest {

    private static final String CURP = "GOLM900515MDFNPR05";

    @Mock CitaRepository citaRepository;
    @Mock EstadoCitaRepository estadoCitaRepository;
    @Mock LineaPagoRepository lineaPagoRepository;
    @Mock MotivoBajaRepository motivoBajaRepository;
    @InjectMocks BajaPacienteService bajaPacienteService;

    private Paciente paciente;

    @BeforeEach
    void datos() {
        paciente = new Paciente();
        paciente.setCurp(CURP);
        MotivoBaja motivo = new MotivoBaja();
        motivo.setMotivo(BajaPacienteService.MOTIVO_CITAS_NO_PAGADAS);
        when(motivoBajaRepository.findByMotivoIgnoreCase(anyString())).thenReturn(Optional.of(motivo));
        when(estadoCitaRepository.findByEstadoIgnoreCase(anyString()))
                .thenAnswer(inv -> Optional.of(estado(inv.getArgument(0))));
        when(citaRepository.findByCurp_CurpAndIdEstadoCita_EstadoIn(eq(CURP), anyCollection())).thenReturn(List.of());
    }

    @Test
    void conCuatroNoPagadasNoDaDeBaja() {
        noPagadas(4L);

        assertThat(bajaPacienteService.darDeBajaSiAcumulaCitasNoPagadas(paciente)).isFalse();
        assertThat(paciente.getFBaja()).isNull();
    }

    @Test
    void conCincoNoPagadasDaDeBajaYCancelaPendientesSinDevolucion() {
        noPagadas(5L);
        Cita porPagar = cita(1, EstadosCita.PAGO_PENDIENTE);
        Cita pagada = cita(2, EstadosCita.PAGADA);
        when(citaRepository.findByCurp_CurpAndIdEstadoCita_EstadoIn(eq(CURP), anyCollection()))
                .thenReturn(List.of(porPagar, pagada));
        LineaPago lineaPorPagar = linea(EstadoPago.POR_PAGAR);
        LineaPago lineaPagada = linea(EstadoPago.PAGADA);
        when(lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(1)).thenReturn(Optional.of(lineaPorPagar));
        when(lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(2)).thenReturn(Optional.of(lineaPagada));

        assertThat(bajaPacienteService.darDeBajaSiAcumulaCitasNoPagadas(paciente)).isTrue();

        assertThat(paciente.getFBaja()).isEqualTo(LocalDate.now());
        assertThat(paciente.getIdMotivoBaja().getMotivo()).isEqualTo(BajaPacienteService.MOTIVO_CITAS_NO_PAGADAS);
        assertThat(porPagar.getIdEstadoCita().getEstado()).isEqualTo(EstadosCita.CANCELADA_SIN_PAGO);
        assertThat(lineaPorPagar.getEstado()).isEqualTo(EstadoPago.CANCELADA.codigo());
        assertThat(pagada.getIdEstadoCita().getEstado()).isEqualTo(EstadosCita.CANCELADA_POR_PACIENTE);
        assertThat(lineaPagada.getEstado()).isEqualTo(EstadoPago.PAGADA.codigo());
        assertThat(lineaPagada.getMontoReembolsado()).isNull();
    }

    @Test
    void pacienteYaDadoDeBajaNoSeVuelveAProcesar() {
        LocalDate bajaAnterior = LocalDate.now().minusDays(3);
        paciente.setFBaja(bajaAnterior);
        noPagadas(9L);

        assertThat(bajaPacienteService.darDeBajaSiAcumulaCitasNoPagadas(paciente)).isFalse();
        assertThat(paciente.getFBaja()).isEqualTo(bajaAnterior);
    }

    private void noPagadas(long total) {
        when(citaRepository.countByCurp_CurpAndIdEstadoCita_Estado(CURP, EstadosCita.CANCELADA_FALTA_PAGO))
                .thenReturn(total);
    }

    private static Cita cita(int id, String estado) {
        Cita c = new Cita();
        c.setId(id);
        c.setIdEstadoCita(estado(estado));
        return c;
    }

    private static LineaPago linea(EstadoPago estado) {
        LineaPago l = new LineaPago();
        l.setEstado(estado.codigo());
        return l;
    }

    private static EstadoCita estado(String nombre) {
        EstadoCita e = new EstadoCita();
        e.setEstado(nombre);
        return e;
    }
}
