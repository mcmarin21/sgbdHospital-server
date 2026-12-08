package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.sql.Timestamp;

/** Lo crea la BD en la primera consulta del paciente (trigger tr_cita_bitacoras). */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "historial_medico", schema = "dbo")
public class HistorialMedico {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial", nullable = false)
    private Integer id;

    @Column(name = "curp", nullable = false, length = 18, unique = true)
    private String curp;

    @Column(name = "f_creacion", nullable = false)
    private Timestamp fCreacion;

    @Column(name = "padecimientos_previos", length = 500)
    private String padecimientosPrevios;

    @Column(name = "peso", precision = 5, scale = 2)
    private BigDecimal peso;

    @Column(name = "estatura", precision = 5, scale = 2)
    private BigDecimal estatura;

    @Column(name = "f_actualizacion")
    private Timestamp fActualizacion;
}
