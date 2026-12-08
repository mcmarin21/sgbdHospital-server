package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Paciente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PacienteRepository extends JpaRepository<Paciente, String> {

    /** Paciente registrado y sin baja: esa persona no puede ser también empleado. */
    @Query("select count(p) > 0 from Paciente p where upper(p.curp) = upper(:curp) and p.fBaja is null")
    boolean esPacienteActivo(@Param("curp") String curp);

    /** Corrige la CURP (llave primaria); las citas, alergias, enfermedades e historial cambian por ON UPDATE CASCADE. */
    @Modifying
    @Query(value = "UPDATE dbo.paciente SET curp = :nueva WHERE curp = :actual", nativeQuery = true)
    int cambiarCurp(@Param("actual") String curpActual, @Param("nueva") String curpNueva);

    /** Búsqueda de la recepción y la administración por CURP o nombre (texto vacío = todos); el nombre sin distinguir acentos. */
    @Query(value = """
            SELECT TOP 100 p.curp, CONCAT(u.nombre, ' ', u.ape_pat, ' ', u.ape_mat) AS nombreCompleto,
                   p.f_nac AS fNac, p.telefono, p.correo, p.tutor, p.f_baja AS fBaja
            FROM dbo.paciente p
            INNER JOIN dbo.usuario u ON u.id_usuario = p.id_usuario
            WHERE :texto = ''
               OR p.curp LIKE CONCAT(:texto, '%')
               OR CONCAT(u.nombre, ' ', u.ape_pat, ' ', u.ape_mat) COLLATE Modern_Spanish_CI_AI
                  LIKE CONCAT('%', :texto, '%') COLLATE Modern_Spanish_CI_AI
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
