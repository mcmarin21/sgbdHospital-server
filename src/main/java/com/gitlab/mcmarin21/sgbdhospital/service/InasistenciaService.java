package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Slf4j
@Service
@RequiredArgsConstructor
public class InasistenciaService {

    private final CitaRepository citaRepository;

    @Scheduled(fixedDelayString = "${hospital.citas.revision-ms:60000}")
    @Transactional
    public void marcarInasistencias() {
        Integer marcadas = citaRepository.marcarInasistencias();
        if (marcadas != null && marcadas > 0) {
            log.info("Citas marcadas como no acudió: {}", marcadas);
        }
    }
}
