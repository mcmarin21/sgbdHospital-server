package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

public record CitaResponse(
        Integer idCita,
        String cedulaProfesional,
        String curp,
        LocalDateTime fecha,
        LocalDateTime fAgendada,
        String estado
) {
}
