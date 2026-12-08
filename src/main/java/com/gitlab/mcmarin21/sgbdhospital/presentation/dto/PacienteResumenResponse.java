package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.PacienteRepository;

import java.time.LocalDate;

public record PacienteResumenResponse(
        String curp,
        String nombreCompleto,
        LocalDate fNac,
        String telefono,
        String correo,
        String tutor,
        LocalDate fBaja
) {
    public static PacienteResumenResponse de(PacienteRepository.PacienteResumen p) {
        return new PacienteResumenResponse(p.getCurp(), p.getNombreCompleto(), p.getFNac(), p.getTelefono(),
                p.getCorreo(), p.getTutor(), p.getFBaja());
    }
}
