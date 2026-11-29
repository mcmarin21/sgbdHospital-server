package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.math.BigDecimal;

@Entity(name = "Especialidad")
public class EspecialidadEntity {

    @Id
    @Column(name = "id_direccion")
    private int id;

    @Column(length = 20, nullable = false)
    private String nombre;

    @Column(precision = 6, scale = 2, nullable = false)
    private BigDecimal precio;

}
