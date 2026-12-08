package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import java.time.LocalTime;

public enum Turno {
    MATUTINO('M', LocalTime.of(7, 0), LocalTime.of(15, 0)),
    VESPERTINO('V', LocalTime.of(15, 0), LocalTime.of(22, 0));

    private final char codigo;
    private final LocalTime inicio;
    private final LocalTime fin;

    Turno(char codigo, LocalTime inicio, LocalTime fin) {
        this.codigo = codigo;
        this.inicio = inicio;
        this.fin = fin;
    }

    public char codigo() {
        return codigo;
    }

    public LocalTime inicio() {
        return inicio;
    }

    public LocalTime fin() {
        return fin;
    }

    public static Turno deCodigo(char codigo) {
        for (Turno t : values()) {
            if (t.codigo == codigo) {
                return t;
            }
        }
        throw new IllegalArgumentException("Turno desconocido: " + codigo);
    }
}
