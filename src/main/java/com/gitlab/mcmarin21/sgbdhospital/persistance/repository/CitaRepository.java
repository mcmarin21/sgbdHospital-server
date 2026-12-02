package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Integer> {

    @Query("""
            select count(c) > 0 from Cita c
            where c.cedulaProfesional.cedulaProfesional = :cedula
              and c.fecha = :fecha
              and c.idEstadoCita.estado not like 'Cancelada%'
            """)
    boolean doctorOcupado(@Param("cedula") String cedulaProfesional, @Param("fecha") Timestamp fecha);

    @Query("""
            select count(c) > 0 from Cita c
            where c.curp.curp = :curp
              and c.fecha = :fecha
              and c.idEstadoCita.estado not like 'Cancelada%'
            """)
    boolean pacienteOcupado(@Param("curp") String curp, @Param("fecha") Timestamp fecha);

    List<Cita> findByCurp_CurpOrderByFechaDesc(String curp);

    List<Cita> findByCedulaProfesional_CedulaProfesionalAndFechaBetweenOrderByFechaAsc(
            String cedulaProfesional, Timestamp desde, Timestamp hasta);

    List<Cita> findByCurp_CurpAndIdEstadoCita_Estado(String curp, String estado);
}
