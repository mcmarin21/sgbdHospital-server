package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Baja de piezas de un lote detectada en el chequeo mensual o al vender (RF 1.1.4). */
public record BajaLoteRequest(@NotNull @Positive Integer cantidad, @NotNull Motivo motivo) {
    public enum Motivo { ANOMALIA, CADUCIDAD }
}
