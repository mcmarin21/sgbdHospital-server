package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Consultorio;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConsultorioRepository extends JpaRepository<Consultorio, Integer> {

    List<Consultorio> findAllByOrderByPisoAscNumeroAsc();

    Optional<Consultorio> findByPisoAndNumero(Integer piso, Integer numero);

    @Query("""
            select c from Consultorio c
            where not exists (
                select 1 from Doctor d
                join d.idEmpleado e
                join e.horarioEmpleados he
                where d.idConsultorio = c
                  and e.activo = true
                  and he.activo = true
                  and he.idHorario.turno = :turno)
            order by c.piso, c.numero
            """)
    List<Consultorio> findLibresEnTurno(@Param("turno") Turno turno);
}
