package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record RecetaRequest(
        @NotBlank @Size(max = 8) String cedulaProfesional,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 3, fraction = 2) BigDecimal peso,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 3, fraction = 2) BigDecimal estatura,
        @NotBlank @Size(max = 250) String diagnostico,
        @Size(max = 250) String observacion,
        @NotNull List<@Valid TratamientoRequest> tratamientos
) {
    public record TratamientoRequest(
            @NotBlank @Size(max = 50) String medicamento,
            @NotBlank @Size(max = 60) String dosis,
            @NotBlank @Size(max = 30) String duracion,
            @Size(max = 250) String observacion
    ) {
    }
}
