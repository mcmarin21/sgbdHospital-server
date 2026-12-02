package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

public enum TipoUsuario {
    PACIENTE(0),
    EMPLEADO(1);

    private final int codigo;

    TipoUsuario(int codigo) {
        this.codigo = codigo;
    }

    public int codigo() {
        return codigo;
    }

    public static TipoUsuario deCodigo(int codigo) {
        for (TipoUsuario t : values()) {
            if (t.codigo == codigo) {
                return t;
            }
        }
        throw new IllegalArgumentException("Tipo de usuario desconocido: " + codigo);
    }
}
