package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDateTime;

public record SurtidoResponse(
        Integer idSolicitud,
        Integer claveProducto,
        String producto,
        Integer cantidad,
        String estado,
        LocalDateTime fSolicitud,
        String solicitadoPor,
        LocalDateTime fRecepcion,
        String recibidoPor,
        String lote
) {
}
