package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

public enum TipoEmpleado {
    DOCTOR(1),
    RECEPCIONISTA(2),
    ADMINISTRADOR(3);

    private final int codigo;

    TipoEmpleado(int codigo) {
        this.codigo = codigo;
    }

    public int codigo() {
        return codigo;
    }

    public static TipoEmpleado deCodigo(int codigo) {
        for (TipoEmpleado t : values()) {
            if (t.codigo == codigo) {
                return t;
            }
        }
        throw new IllegalArgumentException("Tipo de empleado desconocido: " + codigo);
    }
}
