package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.CitaRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Cita que quedó como "Cancelada Doctor"; montoReembolsado es null si no estaba pagada. */
public record CitaCanceladaResponse(
        Integer idCita,
        LocalDateTime fecha,
        String curp,
        String nombrePaciente,
        String especialidad,
        BigDecimal montoReembolsado
) {
    public static CitaCanceladaResponse de(CitaRepository.CitaCanceladaDoctor c) {
        return new CitaCanceladaResponse(c.getIdCita(), c.getFecha(), c.getCurp(), c.getNombrePaciente(),
                c.getEspecialidad(), c.getMontoReembolsado());
    }
}
