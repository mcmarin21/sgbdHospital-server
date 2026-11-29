package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "TipoServicio")
public class TipoServicioEntity {

    @Id
    @Column(name = "idTipoServicio")
    private int id;

    @Column(length = 20, nullable = false)
    private String tipoServicio;
}
