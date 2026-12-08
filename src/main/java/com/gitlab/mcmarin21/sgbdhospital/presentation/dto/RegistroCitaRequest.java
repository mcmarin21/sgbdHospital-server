package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record RegistroCitaRequest(
        @NotBlank @Size(max = 8) String cedulaProfesional,
        @NotBlank @Size(min = 18, max = 18) String curp,
        @NotNull @Future LocalDateTime fecha
) {
}
