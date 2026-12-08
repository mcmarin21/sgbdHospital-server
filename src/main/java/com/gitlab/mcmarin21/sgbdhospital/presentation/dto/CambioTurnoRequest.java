package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import jakarta.validation.constraints.NotNull;

public record CambioTurnoRequest(@NotNull Turno turno) {
}
