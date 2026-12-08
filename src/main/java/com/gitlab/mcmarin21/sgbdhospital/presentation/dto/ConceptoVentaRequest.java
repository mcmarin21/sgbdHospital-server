package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Un concepto del cobro: un producto de la farmacia o un servicio, nunca los dos. */
public record ConceptoVentaRequest(
        Integer claveProducto,
        Integer idServicio,
        @NotNull @Positive Integer cantidad
) {
    @AssertTrue(message = "cada concepto lleva claveProducto o idServicio, no ambos")
    public boolean isProductoOServicio() {
        return (claveProducto == null) != (idServicio == null);
    }
}
