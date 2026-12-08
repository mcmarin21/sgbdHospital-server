package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.AlergiaPaciente;
import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.AlergiaPacienteId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlergiaPacienteRepository extends JpaRepository<AlergiaPaciente, AlergiaPacienteId> {

    List<AlergiaPaciente> findById_Curp(String curp);
}
