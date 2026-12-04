package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PacienteRepository extends JpaRepository<Paciente, String> {

    Optional<Paciente> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    /** Corrige la CURP (llave primaria); las citas, alergias, enfermedades e historial cambian por ON UPDATE CASCADE. */
    @Modifying
    @Query(value = "UPDATE dbo.paciente SET curp = :nueva WHERE curp = :actual", nativeQuery = true)
    int cambiarCurp(@Param("actual") String curpActual, @Param("nueva") String curpNueva);

    /** Búsqueda de la recepción y la administración por CURP o nombre (texto vacío = todos). */
    @Query(value = """
            SELECT TOP 100 p.curp, CONCAT(u.nombre, ' ', u.ape_pat, ' ', u.ape_mat) AS nombreCompleto,
                   p.f_nac AS fNac, p.telefono, p.correo, p.tutor, p.f_baja AS fBaja
            FROM dbo.paciente p
            INNER JOIN dbo.usuario u ON u.id_usuario = p.id_usuario
            WHERE :texto = ''
               OR p.curp LIKE CONCAT(:texto, '%')
               OR CONCAT(u.nombre, ' ', u.ape_pat, ' ', u.ape_mat) LIKE CONCAT('%', :texto, '%')
            ORDER BY u.ape_pat, u.ape_mat, u.nombre
            """, nativeQuery = true)
    List<PacienteResumen> buscar(@Param("texto") String texto);

    interface PacienteResumen {
        String getCurp();

        String getNombreCompleto();

        LocalDate getFNac();

        String getTelefono();

        String getCorreo();

        String getTutor();

        LocalDate getFBaja();
    }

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
