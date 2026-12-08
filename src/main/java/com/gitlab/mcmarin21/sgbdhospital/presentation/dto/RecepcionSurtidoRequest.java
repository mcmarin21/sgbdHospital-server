package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Lo que llega del surtido ya verificado; fCaducidad es obligatoria en medicamentos y vacunas. */
public record RecepcionSurtidoRequest(
        @NotBlank @Size(max = 30) String lote,
        LocalDate fCaducidad,
        @NotNull @Positive Integer cantidad
) {
}
