package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByIdTipoProducto_TipoProductoOrderByNombre(String tipo);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);

    String COLUMNAS_INVENTARIO = """
            SELECT id_producto AS idProducto, nombre, tipo_producto AS tipoProducto, precio, fabricante,
                   existencias, alerta_surtido AS alertaSurtido, id_solicitud_pendiente AS idSolicitudPendiente,
                   cantidad_solicitada AS cantidadSolicitada, piezas_caducadas AS piezasCaducadas
            FROM dbo.vw_inventario
            """;

    /** Inventario desde dbo.vw_inventario; tipo vacío = todos. */
    @Query(value = COLUMNAS_INVENTARIO + """
            WHERE (:tipo = '' OR tipo_producto = :tipo)
              AND (:soloAlerta = 0 OR alerta_surtido = 1)
            ORDER BY tipo_producto, nombre
            """, nativeQuery = true)
    List<ProductoInventario> inventario(@Param("tipo") String tipo, @Param("soloAlerta") boolean soloAlerta);

    @Query(value = COLUMNAS_INVENTARIO + " WHERE id_producto = :id", nativeQuery = true)
    Optional<ProductoInventario> inventarioDe(@Param("id") Integer idProducto);

    interface ProductoInventario {
        Integer getIdProducto();

        String getNombre();

        String getTipoProducto();

        BigDecimal getPrecio();

        String getFabricante();

        Integer getExistencias();

        Boolean getAlertaSurtido();

        Integer getIdSolicitudPendiente();

        Integer getCantidadSolicitada();

        Integer getPiezasCaducadas();
    }
}
