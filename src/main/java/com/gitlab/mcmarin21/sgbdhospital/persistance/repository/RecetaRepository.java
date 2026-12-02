package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Receta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecetaRepository extends JpaRepository<Receta, Integer> {

    boolean existsByIdCita_Id(Integer idCita);

    Optional<Receta> findByIdCita_Id(Integer idCita);

    @Query("""
            select r from Receta r
            where r.idCita.curp.curp = :curp
            order by r.fExpedicion desc
            """)
    List<Receta> findByPaciente(@Param("curp") String curp);
}
