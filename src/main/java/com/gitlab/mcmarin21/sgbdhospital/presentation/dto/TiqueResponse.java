package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Tique de caja (reglas 1.1.7): folio, conceptos, cantidades, importes, total y fecha de pago. */
public record TiqueResponse(
        Integer folio,
        LocalDateTime fecha,
        String recepcionista,
        Integer ventanilla,
        Cliente cliente,
        List<Concepto> conceptos,
        BigDecimal total
) {
    public record Cliente(String nombre, String apePat, String apeMat, String telefono, String curp) {
    }

    /** tipo: Producto o Servicio; clave: claveProducto o idServicio. */
    public record Concepto(String tipo, Integer clave, String concepto, Integer cantidad,
                           BigDecimal precioUnitario, BigDecimal importe) {
    }
}
