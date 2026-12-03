package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, String> {

    Optional<Paciente> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCaseAndCurpNot(String correo, String curp);

    @Query(value = """
            SELECT curp, correo, nombre_paciente AS nombrePaciente, tutor
            FROM dbo.f_pacientes_cumplen_mayoria(:fecha)
            """, nativeQuery = true)
    List<PacienteMayorDeEdad> findCumplenMayoria(@Param("fecha") LocalDate fecha);

    interface PacienteMayorDeEdad {
        String getCurp();

        String getCorreo();

        String getNombrePaciente();

        String getTutor();
    }
}
