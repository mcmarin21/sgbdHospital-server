package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {

    Optional<Empleado> findByIdUsuario_Id(Integer idUsuario);

    Optional<Empleado> findByCurpEmplIgnoreCase(String curpEmpl);

    boolean existsByCurpEmplIgnoreCase(String curpEmpl);

    List<Empleado> findByActivoTrue();

    boolean existsByCurpEmplIgnoreCaseAndActivoTrue(String curpEmpl);

    /** Ejecuta dbo.sp_cambiar_turno_empleado; devuelve las citas del doctor que se cancelaron. */
    @Query(value = "EXEC dbo.sp_cambiar_turno_empleado @id_empleado = :id, @turno = :turno", nativeQuery = true)
    List<CitaRepository.CitaCanceladaDoctor> cambiarTurno(@Param("id") Integer idEmpleado, @Param("turno") String turno);

    /** Ejecuta dbo.sp_baja_empleado; devuelve las citas del doctor que se cancelaron. */
    @Query(value = "EXEC dbo.sp_baja_empleado @id_empleado = :id", nativeQuery = true)
    List<CitaRepository.CitaCanceladaDoctor> darDeBaja(@Param("id") Integer idEmpleado);

    @Query(value = "SELECT dbo.f_turno_empleado(:id)", nativeQuery = true)
    String turnoDe(@Param("id") Integer idEmpleado);

    String COLUMNAS_VISTA = """
            SELECT id_empleado AS idEmpleado, nombre_completo AS nombreCompleto, curp, f_nac AS fNac,
                   f_contratacion AS fContratacion, perfil, turno, activo,
                   cedula_profesional AS cedulaProfesional, especialidad, piso, consultorio, ventanilla
            FROM dbo.vw_empleados
            """;

    /** perfil y activo vacíos/null = sin filtro. */
    @Query(value = COLUMNAS_VISTA + """
            WHERE (:perfil = '' OR perfil = :perfil)
              AND (:soloActivos = 0 OR activo = 1)
            ORDER BY perfil, nombre_completo
            """, nativeQuery = true)
    List<EmpleadoVista> listar(@Param("perfil") String perfil, @Param("soloActivos") boolean soloActivos);

    @Query(value = COLUMNAS_VISTA + " WHERE id_empleado = :id", nativeQuery = true)
    Optional<EmpleadoVista> vista(@Param("id") Integer idEmpleado);

    interface EmpleadoVista {
        Integer getIdEmpleado();

        String getNombreCompleto();

        String getCurp();

        LocalDate getFNac();

        LocalDate getFContratacion();

        String getPerfil();

        String getTurno();

        Boolean getActivo();

        String getCedulaProfesional();

        String getEspecialidad();

        Integer getPiso();

        Integer getConsultorio();

        Integer getVentanilla();
    }
}
