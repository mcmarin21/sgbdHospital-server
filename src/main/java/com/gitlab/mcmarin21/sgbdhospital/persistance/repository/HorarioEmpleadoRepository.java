package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.HorarioEmpleado;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.HorarioEmpleadoId;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HorarioEmpleadoRepository extends JpaRepository<HorarioEmpleado, HorarioEmpleadoId> {

    List<HorarioEmpleado> findByIdEmpleado_Id(Integer idEmpleado);

    List<HorarioEmpleado> findByIdEmpleado_IdAndActivoTrue(Integer idEmpleado);

    @Query("""
            select distinct he.idHorario.turno from HorarioEmpleado he
            where he.idEmpleado.id = :idEmpleado
              and he.activo = true
            """)
    Optional<Turno> findTurnoActual(@Param("idEmpleado") Integer idEmpleado);
}
