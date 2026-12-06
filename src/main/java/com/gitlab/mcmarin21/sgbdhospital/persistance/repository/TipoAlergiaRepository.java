package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.TipoAlergia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TipoAlergiaRepository extends JpaRepository<TipoAlergia, Integer> {

    Optional<TipoAlergia> findFirstByTipoIgnoreCase(String tipo);

    List<TipoAlergia> findAllByOrderByTipoAsc();
}
