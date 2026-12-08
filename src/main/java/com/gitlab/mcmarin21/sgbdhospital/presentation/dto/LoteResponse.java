package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record LoteResponse(
        Integer idLote,
        Integer claveProducto,
        String producto,
        String lote,
        LocalDate fCaducidad,
        Boolean caducado,
        Integer existencias,
        LocalDateTime fRecepcion
) {
}
