package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolEmergencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface SolEmergenciaRepository extends JpaRepository<SolEmergencia, Integer> {

    @Query("select s from SolEmergencia s where s.estado = :estado order by s.fSolicitud asc")
    List<SolEmergencia> pendientes(@Param("estado") Character estado);

    @Query("select s from SolEmergencia s order by s.fSolicitud desc")
    List<SolEmergencia> todas();

    @Query("select s from SolEmergencia s where s.idEmpleado.id = :idEmpleado order by s.fSolicitud desc")
    List<SolEmergencia> delEmpleado(@Param("idEmpleado") Integer idEmpleado);

    boolean existsByIdEmpleado_IdAndFechaAndEstadoIn(Integer idEmpleado, LocalDate fecha, Collection<Character> estados);
}
