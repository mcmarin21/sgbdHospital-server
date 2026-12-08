package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Una alergia o enfermedad crónica que el paciente agrega por nombre. Si ya está en el catálogo solo se asocia; si no,
 * se agrega al catálogo con el tipo indicado (o "Otra" si no se manda).
 */
public record PadecimientoRequest(
        @NotBlank @Size(max = 30) String nombre,
        @Size(max = 30) String tipo
) {
}
