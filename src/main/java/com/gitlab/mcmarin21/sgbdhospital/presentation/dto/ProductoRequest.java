package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Alta de un producto en el catálogo del almacén; empieza sin existencias (llegan con el surtido). */
public record ProductoRequest(
        @NotBlank @Size(max = 50) String nombre,
        @NotNull @Positive Integer idTipoProducto,
        @NotNull @DecimalMin(value = "0", inclusive = false) @Digits(integer = 4, fraction = 2) BigDecimal precio,
        @NotBlank @Size(max = 30) String fabricante
) {
}
