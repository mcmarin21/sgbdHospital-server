package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "enfermedad_cronica", schema = "dbo")
public class EnfermedadCronica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_enfermedadc", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_enfermedadc", nullable = false)
    private TipoEnfermedadc idTipoEnfermedadc;

    @Column(name = "enfermedadc", nullable = false, length = 30)
    private String enfermedadc;

    @ManyToMany
    @JoinTable(name = "enfermedadc_paciente", schema = "dbo",
            joinColumns = @JoinColumn(name = "id_enfermedadc"),
            inverseJoinColumns = @JoinColumn(name = "curp"))
    private Set<Paciente> pacientes = new LinkedHashSet<>();


}