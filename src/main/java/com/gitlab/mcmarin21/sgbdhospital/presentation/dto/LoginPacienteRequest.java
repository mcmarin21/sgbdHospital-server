package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;


public record LoginPacienteRequest(
        @NotBlank String curp,
        @NotBlank String contrasena
) {
}
