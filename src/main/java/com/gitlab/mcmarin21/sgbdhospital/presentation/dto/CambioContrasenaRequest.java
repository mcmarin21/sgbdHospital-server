package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** El paciente cambia su contraseña confirmando la actual; la nueva sigue las reglas del registro. */
public record CambioContrasenaRequest(
        @NotBlank String contrasenaActual,
        @NotBlank @Size(min = 8, max = 20)
        @Pattern(regexp = "(?:\\D*\\d){2}.*", message = "debe tener al menos 2 caracteres numéricos")
        String contrasenaNueva
) {
}
