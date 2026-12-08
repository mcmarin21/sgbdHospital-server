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
@Table(name = "consultorio", schema = "dbo")
public class Consultorio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_consultorio", nullable = false)
    private Integer id;

    @Column(name = "piso", nullable = false)
    private Integer piso;

    @Column(name = "numero", nullable = false)
    private Integer numero;

    @OneToMany(mappedBy = "idConsultorio")
    private Set<Doctor> doctors = new LinkedHashSet<>();


}