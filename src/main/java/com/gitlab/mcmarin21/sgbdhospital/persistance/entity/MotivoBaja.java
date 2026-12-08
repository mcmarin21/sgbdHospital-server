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
@Table(name = "motivo_baja", schema = "dbo")
public class MotivoBaja {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_motivo_baja", nullable = false)
    private Integer id;

    @Column(name = "motivo", nullable = false, length = 30)
    private String motivo;

    @OneToMany(mappedBy = "idMotivoBaja")
    private Set<Paciente> pacientes = new LinkedHashSet<>();


}