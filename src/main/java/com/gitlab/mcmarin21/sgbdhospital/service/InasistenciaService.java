package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EstadoCita;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstadoCitaRepository;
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
public class InasistenciaService {

    private final CitaRepository citaRepository;
    private final EstadoCitaRepository estadoCitaRepository;

    @Scheduled(fixedDelayString = "${hospital.citas.revision-ms:60000}")
    @Transactional
    public void marcarInasistencias() {
        Timestamp limite = Timestamp.valueOf(LocalDateTime.now().minus(CitaService.LIMITE_ASISTENCIA));
        List<Cita> sinPresentarse = citaRepository.findByIdEstadoCita_EstadoAndFechaLessThanEqual(
                EstadosCita.PAGADA, limite);
        if (sinPresentarse.isEmpty()) {
            return;
        }

        EstadoCita noAcudio = estadoCitaRepository.findByEstadoIgnoreCase(EstadosCita.NO_ACUDIO)
                .orElseThrow(() -> new IllegalStateException(
                        "No está configurado el estado de cita '" + EstadosCita.NO_ACUDIO + "'"));

        for (Cita cita : sinPresentarse) {
            cita.setIdEstadoCita(noAcudio);
        }
        log.info("Citas marcadas como no acudió: {}", sinPresentarse.size());
    }
}
