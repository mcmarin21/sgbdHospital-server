package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

public record HorarioDisponibleResponse(
        LocalDateTime inicio,
        LocalDateTime fin
) {
}
