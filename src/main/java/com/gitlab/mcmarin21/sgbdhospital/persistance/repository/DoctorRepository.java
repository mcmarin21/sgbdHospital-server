package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


public interface DoctorRepository extends JpaRepository<Doctor, String> {

    Optional<Doctor> findByIdEmpleado_Id(Integer idEmpleado);

    /** ¿Otro doctor activo del mismo turno ya usa ese consultorio? */
    @Query(value = """
            SELECT CAST(CASE WHEN EXISTS (
                SELECT 1 FROM dbo.doctor d
                INNER JOIN dbo.empleado e ON e.id_empleado = d.id_empleado AND e.activo = 1
                WHERE d.id_consultorio = :idConsultorio
                  AND dbo.f_turno_empleado(e.id_empleado) = :turno
                  AND e.id_empleado <> :excluir) THEN 1 ELSE 0 END AS BIT)
            """, nativeQuery = true)
    Boolean consultorioOcupado(@Param("idConsultorio") Integer idConsultorio, @Param("turno") String turno,
                               @Param("excluir") Integer idEmpleadoExcluido);

    boolean existsByIdEmpleado_Id(Integer idEmpleado);

    @Query(value = "SELECT dbo.f_doctor_disponible_horario(:cedula, :fecha)", nativeQuery = true)
    Boolean disponibleEn(@Param("cedula") String cedulaProfesional, @Param("fecha") LocalDateTime fecha);

    @Query(value = """
            SELECT cedula_profesional AS cedulaProfesional,
                   nombre_completo    AS nombreCompleto,
                   id_especialidad    AS idEspecialidad,
                   especialidad,
                   precio,
                   piso,
                   consultorio
            FROM dbo.f_doctores_disponibles(:idEspecialidad, :desde, :hasta)
            ORDER BY nombre_completo
            """, nativeQuery = true)
    List<DoctorDisponible> findDisponibles(@Param("idEspecialidad") Integer idEspecialidad,
                                           @Param("desde") LocalDate desde,
                                           @Param("hasta") LocalDate hasta);

    @Query(value = """
            SELECT inicio, fin
            FROM dbo.f_horarios_disponibles_doctor(:cedula, :desde, :hasta)
            ORDER BY inicio
            """, nativeQuery = true)
    List<HorarioDisponible> findHorariosDisponibles(@Param("cedula") String cedulaProfesional,
                                                    @Param("desde") LocalDate desde,
                                                    @Param("hasta") LocalDate hasta);

    @Query(value = """
            SELECT fecha
            FROM dbo.f_fechas_disponibles_doctor(:cedula)
            ORDER BY fecha
            """, nativeQuery = true)
    List<LocalDate> findFechasDisponibles(@Param("cedula") String cedulaProfesional);

    interface DoctorDisponible {
        String getCedulaProfesional();

        String getNombreCompleto();

        Integer getIdEspecialidad();

        String getEspecialidad();

        BigDecimal getPrecio();

        Integer getPiso();

        Integer getConsultorio();
    }

    interface HorarioDisponible {
        LocalDateTime getInicio();

        LocalDateTime getFin();
    }
}
