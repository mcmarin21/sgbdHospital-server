package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.MotivoBaja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MotivoBajaRepository extends JpaRepository<MotivoBaja, Integer> {

    Optional<MotivoBaja> findByMotivoIgnoreCase(String motivo);
}
