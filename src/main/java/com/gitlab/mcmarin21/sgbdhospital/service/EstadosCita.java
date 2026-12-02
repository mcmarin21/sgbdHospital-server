package com.gitlab.mcmarin21.sgbdhospital.service;

import java.util.List;

/**
 * Nombres de dbo.estado_cita (Reglas de negocio 1.2.2).
 */
public final class EstadosCita {

    public static final String PAGO_PENDIENTE = "Pago pendiente";
    public static final String PAGADA = "Pagada";
    public static final String CANCELADA_FALTA_PAGO = "Cancelada por falta de pago";
    public static final String CANCELADA_SIN_PAGO = "Cancelada sin pago";
    public static final String CANCELADA_POR_PACIENTE = "Cancelada por paciente";
    public static final String CANCELADA_DOCTOR = "Cancelada Doctor";
    public static final String EN_ATENCION = "En atención";
    public static final String ATENDIDA = "Atendida";
    public static final String NO_ACUDIO = "No acudió";

    /** Citas que siguen vigentes (todavía no se atienden ni se cancelan). */
    public static final List<String> PENDIENTES = List.of(PAGO_PENDIENTE, PAGADA, EN_ATENCION);

    private EstadosCita() {
    }
}
