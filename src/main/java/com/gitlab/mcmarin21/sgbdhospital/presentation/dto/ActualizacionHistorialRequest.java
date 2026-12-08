package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lo que el doctor en consulta registra o corrige (RF 1.2.11). Todo es opcional: null no se toca.
 * Tipo de sangre, alergias y enfermedades se guardan en el perfil del paciente.
 */
public record ActualizacionHistorialRequest(
        @Size(max = 500) String padecimientosPrevios,
        @DecimalMin(value = "0", inclusive = false) @Digits(integer = 3, fraction = 2) BigDecimal peso,
        @DecimalMin(value = "0", inclusive = false) @Digits(integer = 3, fraction = 2) BigDecimal estatura,
        @Size(max = 3) String tipoSangre,
        List<@NotNull Integer> alergias,
        List<@NotNull Integer> enfermedadesCronicas
) {
}
