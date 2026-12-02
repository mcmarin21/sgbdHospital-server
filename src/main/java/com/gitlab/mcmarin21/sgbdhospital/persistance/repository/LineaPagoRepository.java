package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public interface LineaPagoRepository extends JpaRepository<LineaPago, Integer> {

    /** Línea de pago más reciente de la cita. */
    Optional<LineaPago> findFirstByIdCita_IdOrderByIdDesc(Integer idCita);

    /** Líneas en {@code estadoLinea} cuyo plazo ya pasó y cuya cita sigue en {@code estadoCita}. */
    @Query("""
            select l from LineaPago l
            join fetch l.idCita c
            where l.estado = :estadoLinea
              and l.fVencimiento < :ahora
              and c.idEstadoCita.estado = :estadoCita
            """)
    List<LineaPago> findVencidas(@Param("estadoLinea") Character estadoLinea,
                                 @Param("ahora") Timestamp ahora,
                                 @Param("estadoCita") String estadoCita);
}
