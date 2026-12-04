package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

public record SolicitudCambioResponse(
        Integer idSolicitud,
        Integer numeroEmpleado,
        String nombreEmpleado,
        String campo,
        String valorNuevo,
        String estado,
        LocalDateTime fSolicitud,
        Integer resolvio,
        LocalDateTime fResolucion
) {
}
