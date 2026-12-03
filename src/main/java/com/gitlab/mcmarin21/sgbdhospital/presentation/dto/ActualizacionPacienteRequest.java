package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Datos que el propio paciente puede cambiar (RF 1.2.1). Todo es opcional: lo que llegue en null
 * no se toca. En alergias y enfermedadesCronicas se manda la lista completa de ids (lista vacía = ninguna).
 */
public record ActualizacionPacienteRequest(
        @Email @Size(max = 100) String correo,
        @Pattern(regexp = "\\+?\\d{7,14}", message = "debe ser un número telefónico válido") String telefono,
        @Size(max = 3) String tipoSangre,
        @Valid DireccionRequest direccion,
        List<@NotNull Integer> alergias,
        List<@NotNull Integer> enfermedadesCronicas
) {
}
