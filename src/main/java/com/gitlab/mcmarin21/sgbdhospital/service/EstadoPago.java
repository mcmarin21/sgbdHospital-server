package com.gitlab.mcmarin21.sgbdhospital.service;

/**
 * Valores de dbo.estado_linea_pago (linea_pago.estado guarda el código de una letra).
 */
public enum EstadoPago {
    POR_PAGAR('P', "Por pagar"),
    PAGADA('G', "Pagada"),
    REEMBOLSADA('R', "Reembolsada"),
    CANCELADA('C', "Cancelada"),
    VENCIDA('V', "Vencida");

    private final char codigo;
    private final String descripcion;

    EstadoPago(char codigo, String descripcion) {
        this.codigo = codigo;
        this.descripcion = descripcion;
    }

    public char codigo() {
        return codigo;
    }

    public String descripcion() {
        return descripcion;
    }

    public static String descripcionDe(Character codigo) {
        if (codigo == null) {
            return null;
        }
        for (EstadoPago e : values()) {
            if (e.codigo == codigo) {
                return e.descripcion;
            }
        }
        return String.valueOf(codigo);
    }
}
