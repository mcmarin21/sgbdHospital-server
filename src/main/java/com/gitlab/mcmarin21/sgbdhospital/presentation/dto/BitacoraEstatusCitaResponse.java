package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BitacoraEstatusCitaResponse(
        Integer idBitacora,
        Integer idCita,
        LocalDateTime fechaMovimiento,
        String estatus,
        String estatusAnterior,
        LocalDateTime fechaCita,
        String especialidad,
        BigDecimal costo,
        String politicaCancelacion,
        BigDecimal montoDevuelto,
        Integer idUsuario,
        String realizadoPor
) {
}
