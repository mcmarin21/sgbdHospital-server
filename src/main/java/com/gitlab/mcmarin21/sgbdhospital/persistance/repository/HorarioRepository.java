package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Horario;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Turno;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HorarioRepository extends JpaRepository<Horario, Integer> {

    List<Horario> findByTurnoOrderByIdAsc(Turno turno);
}
