package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CitaResponse(
        Integer idCita,
        String cedulaProfesional,
        String curp,
        LocalDateTime fecha,
        LocalDateTime fAgendada,
        String estado,
        PagoResponse pago
) {
    /** Línea de pago de la cita; null si la cita no tiene una. */
    public record PagoResponse(
            Integer idLineaPago,
            BigDecimal importe,
            String estado,
            LocalDateTime fExpedicion,
            LocalDateTime fVencimiento,
            LocalDateTime fPago,
            BigDecimal montoReembolsado,
            LocalDateTime fReembolso
    ) {
    }
}
