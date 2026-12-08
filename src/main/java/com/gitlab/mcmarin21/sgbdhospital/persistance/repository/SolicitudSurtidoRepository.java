package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolicitudSurtido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SolicitudSurtidoRepository extends JpaRepository<SolicitudSurtido, Integer> {

    boolean existsByIdProducto_IdAndEstado(Integer idProducto, Character estado);

    @Query("select s from SolicitudSurtido s where s.estado = :estado order by s.fSolicitud")
    List<SolicitudSurtido> conEstado(@Param("estado") Character estado);

    @Query("select s from SolicitudSurtido s order by s.fSolicitud desc")
    List<SolicitudSurtido> todas();
}
