package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** citasCanceladas solo trae valor en la respuesta de la aprobación. */
public record EmergenciaResponse(
        Integer idSolicitud,
        Integer numeroEmpleado,
        String nombreDoctor,
        LocalDate fecha,
        String motivo,
        String estado,
        LocalDateTime fSolicitud,
        Integer resolvio,
        LocalDateTime fResolucion,
        List<CitaCanceladaResponse> citasCanceladas
) {
}
