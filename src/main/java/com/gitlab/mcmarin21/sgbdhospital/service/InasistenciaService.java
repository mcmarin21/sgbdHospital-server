package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InasistenciaService {

    private final CitaRepository citaRepository;
    private final NotificacionService notificacionService;

    @Scheduled(fixedDelayString = "${hospital.citas.revision-ms:60000}")
    @Transactional
    public void marcarInasistencias() {
        List<CitaRepository.CitaAfectada> marcadas = citaRepository.marcarInasistencias();
        if (marcadas.isEmpty()) {
            return;
        }
        marcadas.forEach(notificacionService::noAcudio);
        log.info("Citas marcadas como no acudió: {}", marcadas.size());
    }
}
