package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;

public record DoctorDisponibleResponse(
        String cedulaProfesional,
        String nombreCompleto,
        Integer idEspecialidad,
        String especialidad,
        BigDecimal precio,
        Integer piso,
        Integer consultorio
) {
}
