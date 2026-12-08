package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.util.List;

/**
 * Resultado de resolver una solicitud de cambio de datos. citasCanceladas solo trae algo al aprobar un cambio de
 * turno de un doctor (sus citas fuera del nuevo turno quedan "Cancelada Doctor").
 */
public record ResolucionCambioResponse(SolicitudCambioResponse solicitud, List<CitaCanceladaResponse> citasCanceladas) {
}
