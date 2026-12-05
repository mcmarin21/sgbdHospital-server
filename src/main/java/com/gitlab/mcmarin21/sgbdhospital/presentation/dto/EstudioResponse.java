package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EstudioRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Un estudio con su estado y fechas: fDisponible y fLimite delimitan cuándo se pueden recoger los resultados. */
public record EstudioResponse(
        Integer idEstudio,
        String curp,
        String persona,
        Boolean pacienteRegistrado,
        String telefono,
        String correo,
        Integer idServicio,
        String estudio,
        String estado,
        LocalDateTime fSolicitud,
        String cedulaProfesional,
        String doctor,
        LocalDateTime fRealizacion,
        LocalDate fDisponible,
        LocalDate fLimite,
        LocalDateTime fEntrega,
        LocalDateTime fDestruccion,
        Integer folio
) {
    public static EstudioResponse de(EstudioRepository.EstudioVista e) {
        String doctor = e.getCedulaProfesional() == null ? null : e.getDoctor();
        return new EstudioResponse(e.getIdEstudio(), e.getCurp(), e.getPersona(), e.getPacienteRegistrado(),
                e.getTelefono(), e.getCorreo(), e.getIdServicio(), e.getEstudio(),
                e.getEstado(), e.getFSolicitud(), e.getCedulaProfesional(), doctor, e.getFRealizacion(),
                e.getFDisponible(), e.getFLimite(), e.getFEntrega(), e.getFDestruccion(), e.getFolio());
    }
}
