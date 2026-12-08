package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoSangre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TipoSangreRepository extends JpaRepository<TipoSangre, Integer> {

    Optional<TipoSangre> findByTipoIgnoreCase(String tipo);
}
