package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** El doctor registra que realizó el estudio y desde qué fecha se pueden recoger los resultados. */
public record RealizacionEstudioRequest(@NotNull @FutureOrPresent LocalDate fDisponible) {
}
