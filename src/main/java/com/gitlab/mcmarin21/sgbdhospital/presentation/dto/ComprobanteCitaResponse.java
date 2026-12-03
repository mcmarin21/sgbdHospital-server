package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Comprobante que recibe el paciente al pagar su cita (RF 1.2.2). */
public record ComprobanteCitaResponse(
        Integer folio,
        Integer folioLineaPago,
        String estado,
        String curp,
        String paciente,
        String doctor,
        String cedulaProfesional,
        String especialidad,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin,
        Integer piso,
        Integer consultorio,
        BigDecimal importe,
        LocalDateTime fPago,
        List<String> politicaCancelacion
) {
}
