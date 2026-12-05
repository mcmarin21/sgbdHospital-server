package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.AplicacionVacunaRepository;
import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;
import com.gitlab.mcmarin21.sgbdhospital.presentation.dto.VacunaAplicadaResponse;
import com.gitlab.mcmarin21.sgbdhospital.service.exception.RecursoNoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Registro de vacunas aplicadas (RF 1.2.5.1); el cobro y la aplicación están en CajaService. */
@Service
@RequiredArgsConstructor
public class VacunaService {

    private final PacienteRepository pacienteRepository;
    private final AplicacionVacunaRepository aplicacionVacunaRepository;

    @Transactional(readOnly = true)
    public List<VacunaAplicadaResponse> delPaciente(String curp) {
        String c = curp.trim().toUpperCase();
        if (!pacienteRepository.existsById(c)) {
            throw new RecursoNoEncontradoException("No existe el paciente con CURP " + c);
        }
        return aplicacionVacunaRepository.delPaciente(c).stream().map(VacunaAplicadaResponse::de).toList();
    }
}
