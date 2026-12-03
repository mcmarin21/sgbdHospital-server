package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;
import java.util.List;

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
        DireccionResponse direccion,
        List<CatalogoResponse> alergias,
        List<CatalogoResponse> enfermedadesCronicas,
        /** Menor de edad: correo y teléfono son del padre, madre o tutor. */
        boolean contactoDelTutor,
        /** Cumplió 18 años y debe cambiar correo y teléfono a los suyos antes de agendar. */
        boolean actualizacionPendiente,
        LocalDate fBaja,
        String motivoBaja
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
