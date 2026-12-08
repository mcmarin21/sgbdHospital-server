package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

/** Datos de una persona por su CURP: de su registro de paciente o de su última compra en caja. */
public record ClienteResponse(
        String curp,
        String nombre,
        String apePat,
        String apeMat,
        String telefono,
        String correo,
        boolean pacienteRegistrado
) {
}
