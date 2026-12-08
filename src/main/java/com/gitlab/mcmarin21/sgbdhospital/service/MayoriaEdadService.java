package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.service.notificacion.NotificacionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** RF 1.2.1: el día que un paciente registrado con tutor cumple 18 años se le pide actualizar su contacto. */
@Slf4j
@Service
@RequiredArgsConstructor
public class MayoriaEdadService {

    private final PacienteRepository pacienteRepository;
    private final NotificacionService notificacionService;

    @Scheduled(cron = "${hospital.pacientes.mayoria-edad-cron:0 0 8 * * *}")
    @Transactional(readOnly = true)
    public void avisarMayoriaDeEdad() {
        List<PacienteRepository.PacienteMayorDeEdad> pacientes = pacienteRepository.findCumplenMayoria(LocalDate.now());
        pacientes.forEach(notificacionService::mayoriaDeEdad);
        if (!pacientes.isEmpty()) {
            log.info("Pacientes que cumplen 18 años avisados: {}", pacientes.size());
        }
    }
}
