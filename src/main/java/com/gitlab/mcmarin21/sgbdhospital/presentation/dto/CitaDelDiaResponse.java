package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

public record CitaDelDiaResponse(
        Integer idCita,
        LocalDateTime fecha,
        String estado,
        String curp,
        String nombrePaciente,
        String cedulaProfesional,
        String nombreDoctor,
        String especialidad,
        Integer piso,
        Integer consultorio
) {
}
