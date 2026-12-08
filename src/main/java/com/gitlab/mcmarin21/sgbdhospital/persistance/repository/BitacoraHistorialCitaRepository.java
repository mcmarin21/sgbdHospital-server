package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.BitacoraHistorialCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BitacoraHistorialCitaRepository extends JpaRepository<BitacoraHistorialCita, Integer> {

    /**
     * Cadenas vacías significan "sin filtro". Con doctorConsulta solo salen los pacientes que
     * ese doctor atiende o atendió (dbo.f_doctor_atiende_paciente).
     */
    @Query(value = """
            SELECT b.*
            FROM dbo.bitacora_historial_cita b
            WHERE (:curp = '' OR b.curp = :curp)
              AND (:cedula = '' OR b.cedula_profesional = :cedula)
              AND b.fecha_cita >= :desde AND b.fecha_cita <= :hasta
              AND (:doctorConsulta = '' OR dbo.f_doctor_atiende_paciente(:doctorConsulta, b.curp) = 1)
            ORDER BY b.id_bitacora DESC
            """, nativeQuery = true)
    List<BitacoraHistorialCita> buscar(@Param("curp") String curp,
                                       @Param("cedula") String cedulaProfesional,
                                       @Param("desde") LocalDate desde,
                                       @Param("hasta") LocalDate hasta,
                                       @Param("doctorConsulta") String cedulaDoctorConsulta);
}
