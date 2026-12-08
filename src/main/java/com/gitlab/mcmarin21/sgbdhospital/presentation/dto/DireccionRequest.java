package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DireccionRequest(
        @NotBlank @Pattern(regexp = "\\d{5}", message = "debe tener 5 dígitos") String codigoP,
        @NotBlank @Size(max = 40) String calle,
        @NotBlank @Size(max = 4) String numExt,
        @Size(max = 4) String numInt,
        @NotBlank @Size(max = 30) String localidad,
        @NotBlank @Size(max = 20) String municipio,
        @NotBlank @Size(max = 20) String entidadFed
) {
}
