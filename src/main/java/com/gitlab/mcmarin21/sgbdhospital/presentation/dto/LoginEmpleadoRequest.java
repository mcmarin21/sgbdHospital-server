package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** RF 1.2.8: el empleado inicia sesión con su número de empleado y contraseña. */
public record LoginEmpleadoRequest(
        @NotNull @Positive Integer numeroEmpleado,
        @NotBlank String contrasena
) {
}
