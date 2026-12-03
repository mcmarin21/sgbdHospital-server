package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CitaPacienteResponse(
        Integer idCita,
        LocalDateTime fecha,
        LocalDateTime fAgendada,
        String estado,
        String cedulaProfesional,
        String nombreDoctor,
        String especialidad,
        Integer piso,
        Integer consultorio,
        Integer idLineaPago,
        BigDecimal importe,
        String estadoPago,
        LocalDateTime fVencimiento,
        LocalDateTime fPago,
        BigDecimal montoReembolsado
) {
}
