package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.LoteProductoRepository;

import java.time.LocalDateTime;

/** Registro de una baja: tipo, fecha y hora, y usuario (RF 1.2.4). */
public record BajaProductoResponse(
        Integer idBaja,
        LocalDateTime fBaja,
        String tipo,
        Integer claveProducto,
        String producto,
        Integer idLote,
        String lote,
        Integer cantidad,
        String usuario
) {
    public static BajaProductoResponse de(LoteProductoRepository.BajaProducto b) {
        return new BajaProductoResponse(b.getIdBaja(), b.getFBaja(), b.getTipo(), b.getIdProducto(), b.getProducto(),
                b.getIdLote(), b.getLote(), b.getCantidad(), b.getUsuario());
    }
}
