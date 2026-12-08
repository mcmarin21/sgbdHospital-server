package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolDiasInhabile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SolDiasInhabileRepository extends JpaRepository<SolDiasInhabile, Integer> {

    @Query("select s from SolDiasInhabile s where s.estado = :estado order by s.fInicio asc")
    List<SolDiasInhabile> pendientes(@Param("estado") Character estado);

    @Query("select s from SolDiasInhabile s order by s.fInicio desc")
    List<SolDiasInhabile> todas();

    @Query("select s from SolDiasInhabile s where s.idEmpleado.id = :idEmpleado order by s.fInicio desc")
    List<SolDiasInhabile> delEmpleado(@Param("idEmpleado") Integer idEmpleado);

    /** ¿El empleado ya tiene una solicitud pendiente o aprobada que se traslape con el periodo? */
    @Query("""
            select count(s) > 0 from SolDiasInhabile s
            where s.idEmpleado.id = :idEmpleado
              and s.estado in ('P', 'A')
              and s.fInicio <= :hasta and s.fFin >= :desde
            """)
    boolean seTraslapa(@Param("idEmpleado") Integer idEmpleado,
                       @Param("desde") LocalDate desde,
                       @Param("hasta") LocalDate hasta);
}
