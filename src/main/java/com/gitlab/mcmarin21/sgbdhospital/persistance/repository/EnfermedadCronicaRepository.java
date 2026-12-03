package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.EnfermedadCronica;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnfermedadCronicaRepository extends JpaRepository<EnfermedadCronica, Integer> {

    List<EnfermedadCronica> findAllByOrderByEnfermedadcAsc();
}
