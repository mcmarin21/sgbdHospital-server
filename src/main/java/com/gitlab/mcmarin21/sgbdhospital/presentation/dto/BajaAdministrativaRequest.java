package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotNull;

/** Baja permanente del paciente por la administración; el motivo sale del catálogo motivo_baja. */
public record BajaAdministrativaRequest(@NotNull Integer idMotivoBaja) {
}
