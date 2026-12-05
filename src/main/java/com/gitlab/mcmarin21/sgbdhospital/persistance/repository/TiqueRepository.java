package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Tique;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TiqueRepository extends JpaRepository<Tique, Integer> {

    String COLUMNAS = """
            SELECT folio, fecha, recepcionista, ventanilla, conceptos, total
            FROM dbo.vw_tiques
            """;

    /** Operaciones de caja (RF 1.2.7) desde dbo.vw_tiques, la más reciente primero. */
    @Query(value = COLUMNAS + """
            WHERE fecha >= :desde AND fecha < :hasta
            ORDER BY fecha DESC, folio DESC
            """, nativeQuery = true)
    List<TiqueResumen> entre(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query(value = COLUMNAS + " WHERE folio = :folio", nativeQuery = true)
    Optional<TiqueResumen> resumen(@Param("folio") Integer folio);

    interface TiqueResumen {
        Integer getFolio();

        LocalDateTime getFecha();

        String getRecepcionista();

        Integer getVentanilla();

        Integer getConceptos();

        BigDecimal getTotal();
    }
}
