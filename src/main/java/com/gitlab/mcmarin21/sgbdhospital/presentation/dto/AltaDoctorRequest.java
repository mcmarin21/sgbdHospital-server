package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.presentation.validation.FechaNacimiento;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** RF 1.2.8.3: la administración da de alta a un doctor. La contraseña sigue las reglas de los pacientes. */
public record AltaDoctorRequest(
        @NotBlank @Size(max = 50) String nombre,
        @NotBlank @Size(max = 50) String apePat,
        @NotBlank @Size(max = 50) String apeMat,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp,
        @NotNull @FechaNacimiento(edadMinima = 18, edadMaxima = 100) LocalDate fNac,
        @NotBlank @Size(min = 8, max = 20)
        @Pattern(regexp = "(?:\\D*\\d){2}.*", message = "debe tener al menos 2 caracteres numéricos") String contrasena,
        @NotNull Turno turno,
        @NotBlank @Pattern(regexp = "\\d{7,8}", message = "debe tener 7 u 8 dígitos") String cedulaProfesional,
        @NotNull Integer idEspecialidad,
        @NotNull Integer idConsultorio
) {
}
