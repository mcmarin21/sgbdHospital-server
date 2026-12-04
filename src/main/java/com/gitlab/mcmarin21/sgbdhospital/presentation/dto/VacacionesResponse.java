package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;

public record VacacionesResponse(
        Integer idSolicitud,
        Integer numeroEmpleado,
        String nombreEmpleado,
        LocalDate fInicio,
        LocalDate fFin,
        String estado
) {
}
