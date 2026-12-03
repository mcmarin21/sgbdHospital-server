package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface LineaPagoRepository extends JpaRepository<LineaPago, Integer> {

    Optional<LineaPago> findFirstByIdCita_IdOrderByIdDesc(Integer idCita);

    /** Ejecuta dbo.sp_vencer_lineas_pago; devuelve las citas canceladas por falta de pago. */
    @Query(value = "EXEC dbo.sp_vencer_lineas_pago", nativeQuery = true)
    List<CitaVencida> vencerLineasPago();

    interface CitaVencida extends CitaRepository.CitaAfectada {
        /** Citas canceladas por falta de pago que acumula el paciente, contando esta. */
        Integer getFaltas();

        /** Si con esta falta el trigger lo dio de baja. */
        Boolean getDadoDeBaja();
    }
}
