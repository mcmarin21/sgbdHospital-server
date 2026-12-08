package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Resultado de iniciar sesión. El cliente manda {@code token} en cada petición como
 * {@code Authorization: Bearer <token>}. Los campos que no aplican al perfil no se envían.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SesionResponse(
        String token,
        String tipoToken,
        Instant expiraEn,
        String perfil,
        Integer idUsuario,
        String nombre,
        String curp,
        Integer numeroEmpleado,
        String cedulaProfesional,
        String especialidad,
        Integer ventanilla,
        PacienteResponse paciente
) {
}
