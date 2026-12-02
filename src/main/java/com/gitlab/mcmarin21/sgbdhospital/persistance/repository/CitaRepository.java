package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Cita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.sql.Timestamp;
import java.util.Collection;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Integer> {

    // La disponibilidad del doctor se valida con DoctorRepository.disponibleEn (función en BD).

    @Query("""
            select count(c) > 0 from Cita c
            where c.curp.curp = :curp
              and c.fecha = :fecha
              and c.idEstadoCita.estado not like 'Cancelada%'
            """)
    boolean pacienteOcupado(@Param("curp") String curp, @Param("fecha") Timestamp fecha);

    /** ¿El paciente ya tiene una cita en alguno de esos estados con el doctor? */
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
}
