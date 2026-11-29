package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "Consultorio")
public class ConsultorioEntity {

    @Id
    @Column(name = "id_consultorio")
    private int id;

    @NotNull
    private int piso;

    @NotNull
    private int numero;
}
