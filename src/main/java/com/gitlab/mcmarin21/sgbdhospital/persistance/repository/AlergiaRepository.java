package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Alergia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlergiaRepository extends JpaRepository<Alergia, Integer> {

    List<Alergia> findAllByOrderByAlergiaAsc();

    Optional<Alergia> findFirstByAlergiaIgnoreCase(String alergia);
}
