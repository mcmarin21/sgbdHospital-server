package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "tratamiento", schema = "dbo")
public class Tratamiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tratamiento", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_receta", nullable = false)
    private Receta idReceta;

    @Column(name = "medicamento", nullable = false, length = 50)
    private String medicamento;

    @Column(name = "dosis", nullable = false, length = 60)
    private String dosis;

    @Column(name = "observacion", length = 250)
    private String observacion;

    @Column(name = "duracion", nullable = false, length = 30)
    private String duracion;


}