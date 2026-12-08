package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EnfermedadCronica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnfermedadCronicaRepository extends JpaRepository<EnfermedadCronica, Integer> {

    List<EnfermedadCronica> findAllByOrderByEnfermedadcAsc();

    Optional<EnfermedadCronica> findFirstByEnfermedadcIgnoreCase(String enfermedadc);
}
