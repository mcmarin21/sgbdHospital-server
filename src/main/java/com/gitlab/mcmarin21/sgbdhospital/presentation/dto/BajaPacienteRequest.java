package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;

/** La baja voluntaria es irreversible para la sesión: se confirma con la contraseña. */
public record BajaPacienteRequest(
        @NotBlank String contrasena
) {
}
