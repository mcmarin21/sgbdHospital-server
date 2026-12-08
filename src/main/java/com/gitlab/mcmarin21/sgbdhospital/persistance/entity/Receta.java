package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "receta", schema = "dbo")
public class Receta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_receta", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cita", nullable = false)
    private Cita idCita;

    @Column(name = "peso", nullable = false, precision = 5, scale = 2)
    private BigDecimal peso;

    @Column(name = "estatura", nullable = false, precision = 5, scale = 2)
    private BigDecimal estatura;

    @Column(name = "observacion", length = 250)
    private String observacion;

    @Column(name = "diagnostico", length = 250)
    private String diagnostico;

    @Column(name = "f_expedicion", nullable = false)
    private Timestamp fExpedicion;

    @OneToMany(mappedBy = "idReceta")
    private Set<Tratamiento> tratamientos = new LinkedHashSet<>();


}