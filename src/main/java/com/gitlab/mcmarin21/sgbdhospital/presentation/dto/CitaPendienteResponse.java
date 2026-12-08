package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

/** Cita de la agenda del doctor que todavía no tiene receta (pagada o en atención). */
public record CitaPendienteResponse(
        Integer idCita,
        LocalDateTime fecha,
        String estado,
        String curp,
        String nombrePaciente
) {
}
