package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.presentation.validation.FechaNacimiento;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** RF 1.2.8.3: la administración corrige CURP, nombre y fecha de nacimiento del paciente (null = no se toca). */
public record CorreccionPacienteRequest(
        @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp,
        @Size(min = 1, max = 50) String nombre,
        @Size(min = 1, max = 50) String apePat,
        @Size(min = 1, max = 50) String apeMat,
        @FechaNacimiento LocalDate fNac
) {
}
