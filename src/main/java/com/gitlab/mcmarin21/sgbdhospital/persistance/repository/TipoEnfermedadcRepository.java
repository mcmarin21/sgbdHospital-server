package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoEnfermedadc;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TipoEnfermedadcRepository extends JpaRepository<TipoEnfermedadc, Integer> {

    Optional<TipoEnfermedadc> findFirstByTipoIgnoreCase(String tipo);

    List<TipoEnfermedadc> findAllByOrderByTipoAsc();
}
