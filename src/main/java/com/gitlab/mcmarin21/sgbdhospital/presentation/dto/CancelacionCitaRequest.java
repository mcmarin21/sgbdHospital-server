package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


public record CancelacionCitaRequest(
        @NotBlank @Size(min = 18, max = 18) String curp
) {
}
