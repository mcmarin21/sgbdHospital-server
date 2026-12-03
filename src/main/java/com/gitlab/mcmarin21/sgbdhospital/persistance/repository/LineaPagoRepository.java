package com.gitlab.mcmarin21.sgbdhospital.persistance.repository;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.LineaPago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.query.Procedure;

import java.util.Optional;

public interface LineaPagoRepository extends JpaRepository<LineaPago, Integer> {

    Optional<LineaPago> findFirstByIdCita_IdOrderByIdDesc(Integer idCita);

    @Procedure(procedureName = "dbo.sp_vencer_lineas_pago", outputParameterName = "canceladas")
    Integer vencerLineasPago();
}
