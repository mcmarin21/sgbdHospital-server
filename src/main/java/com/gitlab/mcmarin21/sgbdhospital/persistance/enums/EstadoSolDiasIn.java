package com.gitlab.mcmarin21.sgbdhospital.persistance.enums;

import lombok.Getter;

@Getter
public enum EstadoSolDiasIn {
    APROBADO ('A'),
    PENDIENTE ('P'),
    RECHAZADO ('R');

    private final Character code;

    private EstadoSolDiasIn(Character code) {
        this.code = code;
    }

}
