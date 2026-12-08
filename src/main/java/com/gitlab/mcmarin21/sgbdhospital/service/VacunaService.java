package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.AplicacionVacunaRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacunaAplicadaResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Registro de vacunas aplicadas (RF 1.2.5.1); el cobro y la aplicación están en CajaService. */
@Service
@RequiredArgsConstructor
public class VacunaService {

    private final AplicacionVacunaRepository aplicacionVacunaRepository;

    @Transactional(readOnly = true)
    public List<VacunaAplicadaResponse> delPaciente(String curp) {
        String c = curp.trim().toUpperCase();
        // Por CURP: también personas sin registro (vacunas y estudios no exigen ser paciente)
        return aplicacionVacunaRepository.delPaciente(c).stream().map(VacunaAplicadaResponse::de).toList();
    }
}
