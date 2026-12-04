package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LoteProducto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface LoteProductoRepository extends JpaRepository<LoteProducto, Integer> {

    Optional<LoteProducto> findByIdProducto_IdAndLoteIgnoreCase(Integer idProducto, String lote);

    @Query("select l from LoteProducto l where l.idProducto.id = :idProducto order by l.fCaducidad, l.id")
    List<LoteProducto> delProducto(@Param("idProducto") Integer idProducto);

    /** Lotes caducados que todavía tienen piezas (chequeo mensual, RF 1.1.4). */
    @Query("""
            select l from LoteProducto l
            where l.fCaducidad < :hoy and l.existencias > 0
            order by l.fCaducidad, l.idProducto.nombre
            """)
    List<LoteProducto> caducados(@Param("hoy") LocalDate hoy);

    /** Ejecuta dbo.sp_baja_lote (anomalía 'A' o caducidad 'C'); devuelve el id de la baja. */
    @Query(value = "EXEC dbo.sp_baja_lote @id_lote = :idLote, @cantidad = :cantidad, @tipo = :tipo, @id_usuario = :idUsuario",
            nativeQuery = true)
    Integer darDeBaja(@Param("idLote") Integer idLote, @Param("cantidad") Integer cantidad,
                      @Param("tipo") String tipo, @Param("idUsuario") Integer idUsuario);

    String COLUMNAS_BAJA = """
            SELECT id_baja AS idBaja, f_baja AS fBaja, tipo, id_producto AS idProducto, producto,
                   id_lote AS idLote, lote, cantidad, usuario
            FROM dbo.vw_bajas_producto
            """;

    @Query(value = COLUMNAS_BAJA + """
            WHERE f_baja >= :desde AND f_baja < :hasta
            ORDER BY f_baja DESC, id_baja DESC
            """, nativeQuery = true)
    List<BajaProducto> bajas(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query(value = COLUMNAS_BAJA + " WHERE id_baja = :id", nativeQuery = true)
    Optional<BajaProducto> baja(@Param("id") Integer idBaja);

    interface BajaProducto {
        Integer getIdBaja();

        LocalDateTime getFBaja();

        String getTipo();

        Integer getIdProducto();

        String getProducto();

        Integer getIdLote();

        String getLote();

        Integer getCantidad();

        String getUsuario();
    }
}
