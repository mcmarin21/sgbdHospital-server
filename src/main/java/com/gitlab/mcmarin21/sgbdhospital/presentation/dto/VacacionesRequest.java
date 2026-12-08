package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Periodo vacacional que pide el doctor (RF 1.2.8.1). */
public record VacacionesRequest(@NotNull LocalDate fInicio, @NotNull LocalDate fFin) {
}
