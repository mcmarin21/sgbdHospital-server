package com.gitlab.mcmarin21.sgbdhospital.presentation.dto;

import com.gitlab.mcmarin21.sgbdhospital.persistance.repository.ProductoRepository;

import java.math.BigDecimal;

/** alertaSurtido: 15 piezas o menos (RF 1.2.4). piezasCaducadas: piezas en lotes caducados por dar de baja. */
public record ProductoInventarioResponse(
        Integer claveProducto,
        String nombre,
        String tipoProducto,
        BigDecimal precio,
        String fabricante,
        Integer existencias,
        Boolean alertaSurtido,
        Integer idSolicitudPendiente,
        Integer cantidadSolicitada,
        Integer piezasCaducadas
) {
    public static ProductoInventarioResponse de(ProductoRepository.ProductoInventario p) {
        return new ProductoInventarioResponse(p.getIdProducto(), p.getNombre(), p.getTipoProducto(), p.getPrecio(),
                p.getFabricante(), p.getExistencias(), p.getAlertaSurtido(), p.getIdSolicitudPendiente(),
                p.getCantidadSolicitada(), p.getPiezasCaducadas());
    }
}
