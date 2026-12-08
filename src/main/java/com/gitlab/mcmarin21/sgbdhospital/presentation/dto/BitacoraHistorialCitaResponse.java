package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record BitacoraHistorialCitaResponse(
        Integer idBitacora,
        Integer idHistorial,
        Integer idCita,
        LocalDateTime fechaMovimiento,
        LocalDate fechaCita,
        LocalTime horaCita,
        String curp,
        String nombrePaciente,
        Integer idReceta,
        String cedulaProfesional,
        String nombreDoctor,
        String estatus,
        String especialidad,
        Integer piso,
        Integer consultorio,
        Integer idUsuario,
        String realizadoPor
) {
}
