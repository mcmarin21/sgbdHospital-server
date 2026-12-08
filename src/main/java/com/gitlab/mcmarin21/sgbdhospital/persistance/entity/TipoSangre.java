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
@Table(name = "tipo_sangre", schema = "dbo")
public class TipoSangre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_sangre", nullable = false)
    private Integer id;

    @Column(name = "tipo", nullable = false, length = 3)
    private String tipo;

    @OneToMany(mappedBy = "idTipoSangre")
    private Set<Paciente> pacientes = new LinkedHashSet<>();


}