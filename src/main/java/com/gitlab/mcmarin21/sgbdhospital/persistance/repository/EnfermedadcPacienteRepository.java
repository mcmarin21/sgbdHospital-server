package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EnfermedadcPaciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EnfermedadcPacienteId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnfermedadcPacienteRepository extends JpaRepository<EnfermedadcPaciente, EnfermedadcPacienteId> {

    List<EnfermedadcPaciente> findById_Curp(String curp);
}
