package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;

public record EspecialidadResponse(
        Integer idEspecialidad,
        String nombre,
        BigDecimal precio
) {
}
