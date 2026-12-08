package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;

/** Vacuna que se puede cobrar: costo total = precio de la vacuna + costo de aplicación (reglas 1.1.6.1). */
public record VacunaCajaResponse(
        Integer claveProducto,
        String nombre,
        BigDecimal precio,
        BigDecimal costoAplicacion,
        BigDecimal costoTotal,
        Integer disponibles
) {
}
