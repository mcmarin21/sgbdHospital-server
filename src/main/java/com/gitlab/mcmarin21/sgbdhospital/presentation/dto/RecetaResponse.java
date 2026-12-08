package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RecetaResponse(
        Integer folio,
        Integer idCita,
        String hospital,
        String nombrePaciente,
        Integer edadPaciente,
        BigDecimal peso,
        BigDecimal estatura,
        String nombreDoctor,
        String cedulaProfesional,
        LocalDateTime fechaConsulta,
        LocalDateTime fExpedicion,
        String diagnostico,
        String observacion,
        List<TratamientoResponse> tratamientos
) {
    public record TratamientoResponse(
            String medicamento,
            String dosis,
            String duracion,
            String observacion
    ) {
    }
}
