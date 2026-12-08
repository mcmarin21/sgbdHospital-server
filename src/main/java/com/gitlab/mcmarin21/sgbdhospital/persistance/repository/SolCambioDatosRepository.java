package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.SolCambioDatos;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SolCambioDatosRepository extends JpaRepository<SolCambioDatos, Integer> {

    @Query("select s from SolCambioDatos s where s.estado = :estado order by s.fSolicitud asc")
    List<SolCambioDatos> pendientes(@Param("estado") Character estado);

    @Query("select s from SolCambioDatos s order by s.fSolicitud desc")
    List<SolCambioDatos> todas();

    @Query("select s from SolCambioDatos s where s.idEmpleado.id = :idEmpleado order by s.fSolicitud desc")
    List<SolCambioDatos> delEmpleado(@Param("idEmpleado") Integer idEmpleado);

    boolean existsByIdEmpleado_IdAndCampoAndEstado(Integer idEmpleado, String campo, Character estado);

    /** Ejecuta dbo.sp_aplicar_cambio_datos: aplica el dato y marca la solicitud como aprobada. */
    @Query(value = "EXEC dbo.sp_aplicar_cambio_datos @id_solicitud = :id, @id_resolvio = :resolvio", nativeQuery = true)
    Integer aplicar(@Param("id") Integer idSolicitud, @Param("resolvio") Integer idEmpleadoResolvio);
}
