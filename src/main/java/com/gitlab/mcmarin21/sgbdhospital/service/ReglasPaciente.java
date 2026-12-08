package com.gitlab.mcmarin21.sgbdhospital.service;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;

import java.time.LocalDate;
import java.time.Period;

public final class ReglasPaciente {

    public static final int MAYORIA_DE_EDAD = 18;

    private ReglasPaciente() {
    }

    public static boolean esMenorDeEdad(Paciente paciente) {
        return Period.between(paciente.getFNac(), LocalDate.now()).getYears() < MAYORIA_DE_EDAD;
    }

    /** Se registró con tutor y ya cumplió 18: debe cambiar correo y teléfono a los suyos antes de agendar. */
    public static boolean tieneActualizacionPendiente(Paciente paciente) {
        boolean tieneTutor = paciente.getTutor() != null && !paciente.getTutor().isBlank();
        return tieneTutor && !esMenorDeEdad(paciente);
    }
}
