package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.TiqueRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TiqueResumenResponse(
        Integer folio,
        LocalDateTime fecha,
        String recepcionista,
        Integer ventanilla,
        Integer conceptos,
        BigDecimal total
) {
    public static TiqueResumenResponse de(TiqueRepository.TiqueResumen t) {
        return new TiqueResumenResponse(t.getFolio(), t.getFecha(), t.getRecepcionista(), t.getVentanilla(),
                t.getConceptos(), t.getTotal());
    }
}
