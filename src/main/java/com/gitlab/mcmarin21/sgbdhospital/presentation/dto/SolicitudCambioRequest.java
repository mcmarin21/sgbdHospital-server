package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import com.gitlab.mcmarin21.sgbdhospital.presentation.validation.FechaNacimiento;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * RF 1.2.8.1: datos sensibles que un doctor o recepcionista pide cambiar; cada dato con valor
 * genera una solicitud que aprueba la administración. Cédula, especialidad y consultorio solo
 * aplican a doctores; ventanilla solo a recepcionistas. El turno lo pueden pedir ambos (RF 1.2.8).
 */
public record SolicitudCambioRequest(
        @Size(min = 1, max = 50) String nombre,
        @Size(min = 1, max = 50) String apePat,
        @Size(min = 1, max = 50) String apeMat,
        @Pattern(regexp = "[A-Za-z0-9]{18}", message = "debe tener 18 caracteres alfanuméricos") String curp,
        @FechaNacimiento(edadMinima = 18, edadMaxima = 100) LocalDate fNac,
        @Pattern(regexp = "\\d{7,8}", message = "debe tener 7 u 8 dígitos") String cedulaProfesional,
        @Positive Integer idEspecialidad,
        @Positive Integer idConsultorio,
        @Positive Integer ventanilla,
        Turno turno
) {
}
