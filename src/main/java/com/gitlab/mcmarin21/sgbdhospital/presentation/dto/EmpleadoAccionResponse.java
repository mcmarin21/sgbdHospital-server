package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.util.List;

/** Resultado de una baja o cambio de turno: el empleado actualizado y las citas que se cancelaron. */
public record EmpleadoAccionResponse(
        EmpleadoResponse empleado,
        List<CitaCanceladaResponse> citasCanceladas
) {
}
