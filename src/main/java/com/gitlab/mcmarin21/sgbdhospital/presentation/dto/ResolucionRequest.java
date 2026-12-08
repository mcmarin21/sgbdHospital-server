package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotNull;

/** Aprobar (true) o rechazar (false) una solicitud. */
public record ResolucionRequest(@NotNull Boolean aprobar) {
}
