package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.EmpleadoRepository;

import java.time.LocalDate;

/** Empleado con su perfil y turno; los datos de doctor o recepcionista son null si no aplican. */
public record EmpleadoResponse(
        Integer numeroEmpleado,
        String nombreCompleto,
        String curp,
        LocalDate fNac,
        LocalDate fContratacion,
        String perfil,
        String turno,
        Boolean activo,
        String cedulaProfesional,
        String especialidad,
        Integer piso,
        Integer consultorio,
        Integer ventanilla
) {
    public static EmpleadoResponse de(EmpleadoRepository.EmpleadoVista v) {
        String turno = v.getTurno() == null ? null : "M".equals(v.getTurno()) ? "Matutino" : "Vespertino";
        return new EmpleadoResponse(v.getIdEmpleado(), v.getNombreCompleto(), v.getCurp(), v.getFNac(),
                v.getFContratacion(), v.getPerfil(), turno, v.getActivo(), v.getCedulaProfesional(),
                v.getEspecialidad(), v.getPiso(), v.getConsultorio(), v.getVentanilla());
    }
}
