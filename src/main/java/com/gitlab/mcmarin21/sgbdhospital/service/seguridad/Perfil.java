package com.gitlab.mcmarin21.sgbdhospital.service.seguridad;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEmpleado;

/** Perfil con el que se inicia sesión (RF 1.2.8); en Spring Security es el rol ROLE_{nombre}. */
public enum Perfil {
    PACIENTE,
    DOCTOR,
    RECEPCIONISTA,
    ADMINISTRADOR;

    public static Perfil de(TipoEmpleado tipo) {
        return switch (tipo) {
            case DOCTOR -> DOCTOR;
            case RECEPCIONISTA -> RECEPCIONISTA;
            case ADMINISTRADOR -> ADMINISTRADOR;
        };
    }
}
