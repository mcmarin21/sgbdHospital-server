package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Entity(name = "Especialidad")
public class EspecialidadEntity {

    @Id
    @Column(name = "idEspecialidad")
    private int id;

    @NotNull
    @Length(max = 20)
    private String nombre;

    @NotNull
    @Column(precision = 6, scale = 2)
    private BigDecimal precio;

}
