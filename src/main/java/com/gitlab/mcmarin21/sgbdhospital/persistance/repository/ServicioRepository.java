package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Servicio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Integer> {

    List<Servicio> findByIdTipoServicio_TipoServicioInOrderByNombre(Collection<String> tipos);

    Optional<Servicio> findFirstByIdTipoServicio_TipoServicioOrderById(String tipo);
}
