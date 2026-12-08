package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** El paciente registra que ya pagó su cita; se identifica con su CURP. */
public record PagoCitaRequest(
        @NotBlank @Size(min = 18, max = 18) String curp
) {
}
