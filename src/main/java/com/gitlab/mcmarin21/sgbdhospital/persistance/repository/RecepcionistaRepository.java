package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Recepcionista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RecepcionistaRepository extends JpaRepository<Recepcionista, Integer> {

    Optional<Recepcionista> findByIdEmpleado_Id(Integer idEmpleado);

    /** ¿Otra recepcionista activa del mismo turno ya tiene esa ventanilla? */
    @Query(value = """
            SELECT CAST(CASE WHEN EXISTS (
                SELECT 1 FROM dbo.recepcionista r
                INNER JOIN dbo.empleado e ON e.id_empleado = r.id_empleado AND e.activo = 1
                WHERE r.ventanilla = :ventanilla
                  AND dbo.f_turno_empleado(e.id_empleado) = :turno
                  AND e.id_empleado <> :excluir) THEN 1 ELSE 0 END AS BIT)
            """, nativeQuery = true)
    Boolean ventanillaOcupada(@Param("ventanilla") Integer ventanilla, @Param("turno") String turno,
                              @Param("excluir") Integer idEmpleadoExcluido);

    boolean existsByIdEmpleado_Id(Integer idEmpleado);

    List<Recepcionista> findByIdEmpleado_ActivoTrue();
}
