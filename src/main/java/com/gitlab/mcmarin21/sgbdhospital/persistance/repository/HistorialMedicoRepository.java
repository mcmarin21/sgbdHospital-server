package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.HistorialMedico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface HistorialMedicoRepository extends JpaRepository<HistorialMedico, Integer> {

    Optional<HistorialMedico> findByCurp(String curp);

    @Query(value = "SELECT dbo.f_doctor_atiende_paciente(:cedula, :curp)", nativeQuery = true)
    Boolean doctorAtiendePaciente(@Param("cedula") String cedulaProfesional, @Param("curp") String curp);

    @Query(value = """
            SELECT id_historial          AS idHistorial,
                   curp,
                   nombre_paciente       AS nombrePaciente,
                   f_nac                 AS fNac,
                   edad,
                   tipo_sangre           AS tipoSangre,
                   padecimientos_previos AS padecimientosPrevios,
                   peso,
                   estatura,
                   f_creacion            AS fCreacion,
                   f_actualizacion       AS fActualizacion
            FROM dbo.f_historial_medico(:curp)
            """, nativeQuery = true)
    Optional<Historial> findHistorial(@Param("curp") String curp);

    interface Historial {
        Integer getIdHistorial();
        String getCurp();
        String getNombrePaciente();
        LocalDate getFNac();
        Integer getEdad();
        String getTipoSangre();
        String getPadecimientosPrevios();
        BigDecimal getPeso();
        BigDecimal getEstatura();
        LocalDateTime getFCreacion();
        LocalDateTime getFActualizacion();
    }
}
