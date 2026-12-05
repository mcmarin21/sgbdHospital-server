package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.presentation.validation.FechaNacimiento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record RegistroPacienteRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp,
        @NotBlank @Size(max = 50) String nombre,
        @NotBlank @Size(max = 50) String apePat,
        @NotBlank @Size(max = 50) String apeMat,
        @NotBlank @Size(min = 8, max = 20)
        @Pattern(regexp = "(?:\\D*\\d){2}.*", message = "debe tener al menos 2 caracteres numéricos")
        String contrasena,
        @NotBlank @Email @Size(max = 100) String correo,
        @NotBlank @Pattern(regexp = "\\+?\\d{7,14}", message = "debe ser un número telefónico válido") String telefono,
        @NotNull @FechaNacimiento LocalDate fNac,
        @Size(max = 150) String tutor,
        @NotBlank @Size(max = 3) String tipoSangre,
        @NotNull @Valid DireccionRequest direccion,
        List<@NotNull Integer> alergias,
        List<@NotNull Integer> enfermedadesCronicas
) {
}
