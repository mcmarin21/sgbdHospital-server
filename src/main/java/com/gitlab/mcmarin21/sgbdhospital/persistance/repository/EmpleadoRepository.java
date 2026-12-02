package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {

    Optional<Empleado> findByIdUsuario_Id(Integer idUsuario);

    Optional<Empleado> findByCurpEmplIgnoreCase(String curpEmpl);

    boolean existsByCurpEmplIgnoreCase(String curpEmpl);

    List<Empleado> findByActivoTrue();
}
