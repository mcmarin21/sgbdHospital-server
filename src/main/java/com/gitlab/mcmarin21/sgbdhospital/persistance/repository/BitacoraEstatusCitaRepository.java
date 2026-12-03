package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.BitacoraEstatusCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;

public interface BitacoraEstatusCitaRepository extends JpaRepository<BitacoraEstatusCita, Integer> {

    /** idCita = 0 y estatus = '' significan "sin filtro". */
    @Query("""
            SELECT b FROM BitacoraEstatusCita b
            WHERE (:idCita = 0 OR b.idCita = :idCita)
              AND (:estatus = '' OR b.estatus = :estatus)
              AND b.fMovimiento >= :desde AND b.fMovimiento < :hasta
            ORDER BY b.id DESC
            """)
    List<BitacoraEstatusCita> buscar(@Param("idCita") int idCita,
                                     @Param("estatus") String estatus,
                                     @Param("desde") Timestamp desde,
                                     @Param("hasta") Timestamp hasta);
}
