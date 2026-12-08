package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Lo mínimo para pagar la cita recién agendada: su id, cuánto cuesta y hasta cuándo se puede pagar. */
public record CitaRegistradaResponse(Integer idCita, BigDecimal importe, LocalDateTime fVencimiento) {

    public static Respuesta de(CitaResponse cita) {
        CitaResponse.PagoResponse pago = cita.pago();
        return Respuesta.ok("Cita agendada", new CitaRegistradaResponse(cita.idCita(),
                pago == null ? null : pago.importe(), pago == null ? null : pago.fVencimiento()));
    }
}
