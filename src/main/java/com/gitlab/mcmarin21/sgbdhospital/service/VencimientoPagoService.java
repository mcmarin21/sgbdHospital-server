package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LineaPagoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class VencimientoPagoService {

    private final LineaPagoRepository lineaPagoRepository;
    private final EstadoCitaRepository estadoCitaRepository;
    private final BajaPacienteService bajaPacienteService;

    @Scheduled(fixedDelayString = "${hospital.pagos.revision-ms:60000}")
    @Transactional
    public void vencerPagosPendientes() {
        List<LineaPago> vencidas = lineaPagoRepository.findVencidas(
                EstadoPago.POR_PAGAR.codigo(),
                Timestamp.valueOf(LocalDateTime.now()),
                EstadosCita.PAGO_PENDIENTE);
        if (vencidas.isEmpty()) {
            return;
        }

        EstadoCita canceladaFaltaPago = estadoCitaRepository
                .findByEstadoIgnoreCase(EstadosCita.CANCELADA_FALTA_PAGO)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + EstadosCita.CANCELADA_FALTA_PAGO + "'"));

        for (LineaPago linea : vencidas) {
            linea.setEstado(EstadoPago.VENCIDA.codigo());
            linea.getIdCita().setIdEstadoCita(canceladaFaltaPago);
        }
        log.info("Citas canceladas por falta de pago: {}", vencidas.size());

        vencidas.stream()
                .map(l -> l.getIdCita().getCurp())
                .distinct()
                .forEach(bajaPacienteService::darDeBajaSiAcumulaCitasNoPagadas);
    }
}
