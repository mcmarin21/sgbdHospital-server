package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** null = no se toca. Las existencias solo cambian con surtidos y bajas. */
public record ActualizacionProductoRequest(
        @Size(min = 1, max = 50) String nombre,
        @DecimalMin(value = "0", inclusive = false) @Digits(integer = 4, fraction = 2) BigDecimal precio,
        @Size(min = 1, max = 30) String fabricante
) {
}
