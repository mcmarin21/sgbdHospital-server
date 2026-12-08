package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.AplicacionVacunaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Registro de una vacuna aplicada (RF 1.2.5.1): vacuna, lote, fecha y hora, tique y quién la registró. */
public record VacunaAplicadaResponse(
        Integer idAplicacion,
        Integer claveProducto,
        String vacuna,
        String lote,
        LocalDate fCaducidadLote,
        LocalDateTime fAplicacion,
        Integer folio,
        String registro
) {
    public static VacunaAplicadaResponse de(AplicacionVacunaRepository.VacunaAplicada v) {
        return new VacunaAplicadaResponse(v.getIdAplicacion(), v.getIdProducto(), v.getVacuna(), v.getLote(),
                v.getFCaducidad(), v.getFAplicacion(), v.getFolio(), v.getRegistro());
    }
}
