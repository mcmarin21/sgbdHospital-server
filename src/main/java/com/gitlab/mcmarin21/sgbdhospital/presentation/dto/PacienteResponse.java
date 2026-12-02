package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;

public record PacienteResponse(
        String curp,
        Integer idUsuario,
        String nombre,
        String apePat,
        String apeMat,
        String correo,
        String telefono,
        LocalDate fNac,
        String tutor,
        String tipoSangre,
        DireccionResponse direccion
) {
    public record DireccionResponse(
            String codigoP,
            String calle,
            String numExt,
            String numInt,
            String localidad,
            String municipio,
            String entidadFed
    ) {
    }
}
