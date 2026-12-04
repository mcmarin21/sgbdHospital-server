package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * origen: PACIENTE (por defecto) aplica la política de cancelación; DOCTOR la usa solo la
 * recepción para cancelar en representación del doctor (estatus "Cancelada Doctor", 100 % de reembolso).
 */
public record CancelacionCitaRequest(
        @NotBlank @Size(min = 18, max = 18) String curp,
        Origen origen
) {
    public enum Origen { PACIENTE, DOCTOR }

    public CancelacionCitaRequest(String curp) {
        this(curp, null);
    }

    public boolean porDoctor() {
        return origen == Origen.DOCTOR;
    }
}
