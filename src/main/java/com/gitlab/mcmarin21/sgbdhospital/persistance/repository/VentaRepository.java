package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Integer> {

    @Query("""
            select v from Tique t join t.ventas v
            left join fetch v.idProducto left join fetch v.idServicio
            where t.id = :folio order by v.id
            """)
    List<Venta> delTique(@Param("folio") Integer folio);
}
