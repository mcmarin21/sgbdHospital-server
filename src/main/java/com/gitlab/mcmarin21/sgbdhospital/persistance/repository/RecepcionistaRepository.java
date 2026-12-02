package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecepcionistaRepository extends JpaRepository<Recepcionista, Integer> {

    Optional<Recepcionista> findByIdEmpleado_Id(Integer idEmpleado);

    boolean existsByIdEmpleado_Id(Integer idEmpleado);

    List<Recepcionista> findByIdEmpleado_ActivoTrue();
}
