package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "MotivoBaja")
public class MotivoBajaEntity {

    @Id
    @Column(name = "id_motivoBaja")
    private Integer id;

    @Column(length = 30, nullable = false)
    private String motivo;
}
