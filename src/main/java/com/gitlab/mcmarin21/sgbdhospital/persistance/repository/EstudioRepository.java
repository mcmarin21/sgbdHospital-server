package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Estudio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EstudioRepository extends JpaRepository<Estudio, Integer> {

    String COLUMNAS = """
            SELECT id_estudio AS idEstudio, curp, persona, paciente_registrado AS pacienteRegistrado, telefono,
                   correo, id_servicio AS idServicio, estudio,
                   id_estado AS idEstado, estado, f_solicitud AS fSolicitud, cedula_profesional AS cedulaProfesional,
                   doctor, f_realizacion AS fRealizacion, f_disponible AS fDisponible, f_limite AS fLimite,
                   f_entrega AS fEntrega, f_destruccion AS fDestruccion, folio
            FROM dbo.vw_estudios
            """;

    /** estados: códigos P, R, E, D separados por coma; curp vacía = todos los pacientes. */
    @Query(value = COLUMNAS + """
            WHERE id_estado IN (:estados) AND (:curp = '' OR curp = :curp)
            ORDER BY f_solicitud DESC, id_estudio DESC
            """, nativeQuery = true)
    List<EstudioVista> buscar(@Param("estados") List<String> estados, @Param("curp") String curp);

    @Query(value = COLUMNAS + " WHERE curp = :curp ORDER BY f_solicitud DESC, id_estudio DESC", nativeQuery = true)
    List<EstudioVista> delPaciente(@Param("curp") String curp);

    @Query(value = COLUMNAS + " WHERE id_estudio = :id", nativeQuery = true)
    Optional<EstudioVista> vista(@Param("id") Integer idEstudio);

    /** dbo.f_sumar_dias_habiles: la fecha límite son 7 días hábiles después de la fecha para recoger. */
    @Query(value = "SELECT dbo.f_sumar_dias_habiles(:fecha, :dias)", nativeQuery = true)
    LocalDate sumarDiasHabiles(@Param("fecha") LocalDate fecha, @Param("dias") Integer dias);

    /** Ejecuta dbo.sp_destruir_estudios_vencidos; devuelve cuántos estudios marcó como destruidos. */
    @Query(value = "EXEC dbo.sp_destruir_estudios_vencidos", nativeQuery = true)
    Integer destruirVencidos();

    interface EstudioVista {
        Integer getIdEstudio();

        String getCurp();

        String getPersona();

        Boolean getPacienteRegistrado();

        String getTelefono();

        String getCorreo();

        Integer getIdServicio();

        String getEstudio();

        String getIdEstado();

        String getEstado();

        LocalDateTime getFSolicitud();

        String getCedulaProfesional();

        String getDoctor();

        LocalDateTime getFRealizacion();

        LocalDate getFDisponible();

        LocalDate getFLimite();

        LocalDateTime getFEntrega();

        LocalDateTime getFDestruccion();

        Integer getFolio();
    }
}
