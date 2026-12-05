package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.AplicacionVacuna;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AplicacionVacunaRepository extends JpaRepository<AplicacionVacuna, Integer> {

    /** Vacunas aplicadas a un paciente desde dbo.vw_vacunas_aplicadas, la más reciente primero. */
    @Query(value = """
            SELECT id_aplicacion AS idAplicacion, id_producto AS idProducto, vacuna, lote,
                   f_caducidad AS fCaducidad, f_aplicacion AS fAplicacion, folio, registro
            FROM dbo.vw_vacunas_aplicadas
            WHERE curp = :curp
            ORDER BY f_aplicacion DESC, id_aplicacion DESC
            """, nativeQuery = true)
    List<VacunaAplicada> delPaciente(@Param("curp") String curp);

    interface VacunaAplicada {
        Integer getIdAplicacion();

        Integer getIdProducto();

        String getVacuna();

        String getLote();

        LocalDate getFCaducidad();

        LocalDateTime getFAplicacion();

        Integer getFolio();

        String getRegistro();
    }
}
