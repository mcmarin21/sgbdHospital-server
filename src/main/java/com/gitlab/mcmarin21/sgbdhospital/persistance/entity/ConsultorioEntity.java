package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "Consultorio")
public class ConsultorioEntity {

    @Id
    @Column(name = "id_consultorio")
    private int id;

    @Column(nullable = false)
    private int piso;

    @Column(nullable = false)
    private int numero;
}
