package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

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

    /** ¿El doctor tiene citas pendientes (estados dados) entre esas fechas? */
    @Query("""
            select count(c) > 0 from Cita c
            where c.cedulaProfesional.cedulaProfesional = :cedula
              and c.fecha >= :desde and c.fecha < :hasta
              and c.idEstadoCita.estado in :estados
            """)
    boolean doctorTieneCitasEntre(@Param("cedula") String cedulaProfesional,
                                  @Param("desde") Timestamp desde,
                                  @Param("hasta") Timestamp hasta,
                                  @Param("estados") Collection<String> estados);

    boolean existsByCedulaProfesional_CedulaProfesionalAndIdEstadoCita_EstadoIn(String cedulaProfesional,
                                                                                Collection<String> estados);

    List<Cita> findByCedulaProfesional_CedulaProfesionalAndFechaBetweenOrderByFechaAsc(
            String cedulaProfesional, Timestamp desde, Timestamp hasta);

    List<Cita> findByCurp_CurpAndIdEstadoCita_Estado(String curp, String estado);

    /** Ejecuta dbo.sp_marcar_inasistencias; devuelve las citas que quedaron como "No acudió". */
    @Query(value = "EXEC dbo.sp_marcar_inasistencias", nativeQuery = true)
    List<CitaAfectada> marcarInasistencias();

    /**
     * Citas del paciente desde dbo.f_citas_paciente. Los filtros siempre llevan valor
     * (fechas extremas y estado vacío = sin filtro) para no mandar NULL sin tipo a SQL Server.
     */
    @Query(value = """
            SELECT id_cita            AS idCita,
                   fecha,
                   f_agendada         AS fAgendada,
                   estado,
                   cedula_profesional AS cedulaProfesional,
                   nombre_doctor      AS nombreDoctor,
                   especialidad,
                   piso,
                   consultorio,
                   id_linea_pago      AS idLineaPago,
                   importe,
                   estado_pago        AS estadoPago,
                   f_vencimiento      AS fVencimiento,
                   f_pago             AS fPago,
                   monto_reembolsado  AS montoReembolsado
            FROM dbo.f_citas_paciente(:curp)
            WHERE fecha >= :desde
              AND fecha <  :hasta
              AND (:estado = '' OR estado = :estado)
            ORDER BY fecha DESC
            """, nativeQuery = true)
    List<CitaPaciente> findDelPaciente(@Param("curp") String curp,
                                       @Param("desde") LocalDateTime desde,
                                       @Param("hasta") LocalDateTime hasta,
                                       @Param("estado") String estado);

    /** Una cita del paciente (misma forma que {@link #findDelPaciente}); vacío si no existe o es de otro paciente. */
    @Query(value = """
            SELECT id_cita            AS idCita,
                   fecha,
                   f_agendada         AS fAgendada,
                   estado,
                   cedula_profesional AS cedulaProfesional,
                   nombre_doctor      AS nombreDoctor,
                   especialidad,
                   piso,
                   consultorio,
                   id_linea_pago      AS idLineaPago,
                   importe,
                   estado_pago        AS estadoPago,
                   f_vencimiento      AS fVencimiento,
                   f_pago             AS fPago,
                   monto_reembolsado  AS montoReembolsado
            FROM dbo.f_citas_paciente(:curp)
            WHERE id_cita = :idCita
            """, nativeQuery = true)
    Optional<CitaPaciente> findDelPacientePorId(@Param("curp") String curp, @Param("idCita") Integer idCita);

    List<Cita> findByCurp_CurpAndIdEstadoCita_EstadoIn(String curp, Collection<String> estados);

    boolean existsByCurp_CurpAndIdEstadoCita_EstadoIn(String curp, Collection<String> estados);

    boolean existsByCedulaProfesional_CedulaProfesionalAndCurp_CurpAndIdEstadoCita_Estado(
            String cedulaProfesional, String curp, String estado);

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

    /** Todas las citas de ese día (para la recepción), misma forma que {@link #findDelDiaPaciente}. */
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
            FROM dbo.f_citas_del_dia(:fecha)
            ORDER BY fecha
            """, nativeQuery = true)
    List<CitaDelDia> findDelDia(@Param("fecha") LocalDate fecha);

    /**
     * Ejecuta dbo.sp_cancelar_citas_doctor para una sola cita (la recepción cancela en
     * representación del doctor). Devuelve la cita cancelada, o nada si ya no se podía cancelar.
     */
    @Query(value = "EXEC dbo.sp_cancelar_citas_doctor @cedula = :cedula, @id_cita = :idCita", nativeQuery = true)
    List<CitaCanceladaDoctor> cancelarCitaPorDoctor(@Param("cedula") String cedulaProfesional,
                                                    @Param("idCita") Integer idCita);

    /** Emergencia del doctor: dbo.sp_cancelar_citas_doctor sin cita cancela sus citas pendientes de hoy. */
    @Query(value = "EXEC dbo.sp_cancelar_citas_doctor @cedula = :cedula", nativeQuery = true)
    List<CitaCanceladaDoctor> cancelarCitasDelDiaPorDoctor(@Param("cedula") String cedulaProfesional);

    /** Cita que quedó como "Cancelada Doctor"; montoReembolsado es null si no estaba pagada. */
    interface CitaCanceladaDoctor extends CitaAfectada {
        BigDecimal getMontoReembolsado();
    }

    /** Cita que un procedimiento cambió de estado, con lo necesario para avisar al paciente. */
    interface CitaAfectada {
        Integer getIdCita();

        LocalDateTime getFecha();

        String getCurp();

        String getCorreo();

        String getNombrePaciente();

        String getEspecialidad();
    }

    interface CitaPaciente {
        Integer getIdCita();

        LocalDateTime getFecha();

        LocalDateTime getFAgendada();

        String getEstado();

        String getCedulaProfesional();

        String getNombreDoctor();

        String getEspecialidad();

        Integer getPiso();

        Integer getConsultorio();

        Integer getIdLineaPago();

        BigDecimal getImporte();

        String getEstadoPago();

        LocalDateTime getFVencimiento();

        LocalDateTime getFPago();

        BigDecimal getMontoReembolsado();
    }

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
