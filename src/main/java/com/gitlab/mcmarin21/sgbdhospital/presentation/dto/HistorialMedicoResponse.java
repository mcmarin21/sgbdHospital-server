package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** RF 1.1.11. Tipo de sangre, alergias y enfermedades vienen del perfil del paciente. */
public record HistorialMedicoResponse(
        Integer idHistorial,
        String curp,
        String nombrePaciente,
        LocalDate fNac,
        Integer edad,
        String tipoSangre,
        List<CatalogoResponse> alergias,
        List<CatalogoResponse> enfermedadesCronicas,
        String padecimientosPrevios,
        BigDecimal peso,
        BigDecimal estatura,
        LocalDateTime fCreacion,
        LocalDateTime fActualizacion
) {
}
