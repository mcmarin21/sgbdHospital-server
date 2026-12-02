package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.MotivoBaja;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.MotivoBajaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BajaPacienteService {

    public static final int LIMITE_CITAS_NO_PAGADAS = 5;
    public static final String MOTIVO_CITAS_NO_PAGADAS = "Acumula 5 citas no pagadas";

    private final CitaRepository citaRepository;
    private final EstadoCitaRepository estadoCitaRepository;
    private final LineaPagoRepository lineaPagoRepository;
    private final MotivoBajaRepository motivoBajaRepository;

    @Transactional
    public boolean darDeBajaSiAcumulaCitasNoPagadas(Paciente paciente) {
        if (paciente.getFBaja() != null) {
            return false;
        }
        long noPagadas = citaRepository.countByCurp_CurpAndIdEstadoCita_Estado(
                paciente.getCurp(), EstadosCita.CANCELADA_FALTA_PAGO);
        if (noPagadas < LIMITE_CITAS_NO_PAGADAS) {
            return false;
        }

        MotivoBaja motivo = motivoBajaRepository.findByMotivoIgnoreCase(MOTIVO_CITAS_NO_PAGADAS)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el motivo de baja '" + MOTIVO_CITAS_NO_PAGADAS + "'"));
        paciente.setFBaja(LocalDate.now());
        paciente.setIdMotivoBaja(motivo);

        cancelarPendientesSinDevolucion(paciente);
        log.info("Paciente {} dado de baja por acumular {} citas no pagadas", paciente.getCurp(), noPagadas);
        return true;
    }

    private void cancelarPendientesSinDevolucion(Paciente paciente) {
        List<Cita> pendientes = citaRepository.findByCurp_CurpAndIdEstadoCita_EstadoIn(
                paciente.getCurp(), List.of(EstadosCita.PAGO_PENDIENTE, EstadosCita.PAGADA));
        if (pendientes.isEmpty()) {
            return;
        }
        EstadoCita sinPago = estadoCita(EstadosCita.CANCELADA_SIN_PAGO);
        EstadoCita porPaciente = estadoCita(EstadosCita.CANCELADA_POR_PACIENTE);

        for (Cita cita : pendientes) {
            if (EstadosCita.PAGO_PENDIENTE.equalsIgnoreCase(cita.getIdEstadoCita().getEstado())) {
                cita.setIdEstadoCita(sinPago);
                lineaPagoRepository.findFirstByIdCita_IdOrderByIdDesc(cita.getId())
                        .ifPresent(l -> l.setEstado(EstadoPago.CANCELADA.codigo()));
            } else {
                cita.setIdEstadoCita(porPaciente);
            }
        }
    }

    private EstadoCita estadoCita(String nombre) {
        return estadoCitaRepository.findByEstadoIgnoreCase(nombre)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + nombre + "'"));
    }
}
