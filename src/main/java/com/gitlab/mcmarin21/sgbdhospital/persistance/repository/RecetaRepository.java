package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.Receta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RecetaRepository extends JpaRepository<Receta, Integer> {

    boolean existsByIdCita_Id(Integer idCita);

    Optional<Receta> findByIdCita_Id(Integer idCita);

    @Query("""
            select r from Receta r
            where r.idCita.curp.curp = :curp
            order by r.fExpedicion desc
            """)
    List<Receta> findByPaciente(@Param("curp") String curp);

    @Query(value = """
            SELECT folio,
                   id_cita            AS idCita,
                   nombre_paciente    AS nombrePaciente,
                   edad_paciente      AS edadPaciente,
                   peso,
                   estatura,
                   nombre_doctor      AS nombreDoctor,
                   cedula_profesional AS cedulaProfesional,
                   fecha_consulta     AS fechaConsulta,
                   fecha_expedicion   AS fechaExpedicion,
                   diagnostico,
                   observacion
            FROM dbo.f_receta_impresion(:idCita)
            """, nativeQuery = true)
    Optional<RecetaImpresion> findImpresionPorCita(@Param("idCita") Integer idCita);

    interface RecetaImpresion {
        Integer getFolio();

        Integer getIdCita();

        String getNombrePaciente();

        Integer getEdadPaciente();

        BigDecimal getPeso();

        BigDecimal getEstatura();

        String getNombreDoctor();

        String getCedulaProfesional();

        LocalDateTime getFechaConsulta();

        LocalDateTime getFechaExpedicion();

        String getDiagnostico();

        String getObservacion();
    }
}
