package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Integer> {


    @Query("""
            select count(c) > 0 from Cita c
            where c.curp.curp = :curp
              and c.fecha = :fecha
              and c.idEstadoCita.estado not like 'Cancelada%'
            """)
    boolean pacienteOcupado(@Param("curp") String curp, @Param("fecha") Timestamp fecha);

    @Query("""
            select count(c) > 0 from Cita c
            where c.curp.curp = :curp
              and c.cedulaProfesional.cedulaProfesional = :cedula
              and c.idEstadoCita.estado in :estados
            """)
    boolean tieneCitaConDoctorEnEstados(@Param("curp") String curp,
                                        @Param("cedula") String cedulaProfesional,
                                        @Param("estados") Collection<String> estados);

    List<Cita> findByCurp_CurpOrderByFechaDesc(String curp);

    List<Cita> findByCedulaProfesional_CedulaProfesionalAndFechaBetweenOrderByFechaAsc(
            String cedulaProfesional, Timestamp desde, Timestamp hasta);

    List<Cita> findByCurp_CurpAndIdEstadoCita_Estado(String curp, String estado);

    @Procedure(procedureName = "dbo.sp_marcar_inasistencias", outputParameterName = "marcadas")
    Integer marcarInasistencias();

    List<Cita> findByCurp_CurpAndIdEstadoCita_EstadoIn(String curp, Collection<String> estados);

    boolean existsByCurp_CurpAndIdEstadoCita_EstadoIn(String curp, Collection<String> estados);

    @Query(value = """
            SELECT id_cita AS idCita,
                   fecha,
                   estado,
                   curp,
                   nombre_paciente AS nombrePaciente
            FROM dbo.f_citas_pendientes_atender(:cedula, :fecha)
            ORDER BY fecha
            """, nativeQuery = true)
    List<CitaPendienteAtender> findPendientesAtender(@Param("cedula") String cedulaProfesional,
                                                     @Param("fecha") LocalDate fecha);

    @Query(value = """
            SELECT id_cita            AS idCita,
                   fecha,
                   estado,
                   curp,
                   nombre_paciente    AS nombrePaciente,
                   cedula_profesional AS cedulaProfesional,
                   nombre_doctor      AS nombreDoctor,
                   especialidad,
                   piso,
                   consultorio
            FROM dbo.f_citas_del_dia_paciente(:curp, :fecha)
            ORDER BY fecha
            """, nativeQuery = true)
    List<CitaDelDia> findDelDiaPaciente(@Param("curp") String curp, @Param("fecha") LocalDate fecha);

    interface CitaPendienteAtender {
        Integer getIdCita();

        LocalDateTime getFecha();

        String getEstado();

        String getCurp();

        String getNombrePaciente();
    }

    interface CitaDelDia {
        Integer getIdCita();

        LocalDateTime getFecha();

        String getEstado();

        String getCurp();

        String getNombrePaciente();

        String getCedulaProfesional();

        String getNombreDoctor();

        String getEspecialidad();

        Integer getPiso();

        Integer getConsultorio();
    }
}
