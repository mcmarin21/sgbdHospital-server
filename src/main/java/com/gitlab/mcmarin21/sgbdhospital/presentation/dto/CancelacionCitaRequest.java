package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Mientras no haya sesión, el paciente se identifica con su CURP; debe coincidir con la de la cita.
 */
public record CancelacionCitaRequest(
        @NotBlank @Size(min = 18, max = 18) String curp
) {
}
