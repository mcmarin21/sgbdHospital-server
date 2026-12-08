package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Cobro en caja (RF 1.2.7): uno o más conceptos; el cliente es opcional (venta al público general). */
public record VentaRequest(
        @Valid ClienteRequest cliente,
        @NotEmpty(message = "debe haber al menos un concepto") List<@NotNull @Valid ConceptoVentaRequest> conceptos
) {
}
