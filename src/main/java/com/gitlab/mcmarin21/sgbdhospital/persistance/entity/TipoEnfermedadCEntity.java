package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "tipo_enfermedadc")
public class TipoEnfermedadCEntity {

    @Id
    @Column(name = "id_tipo_enfermedadc")
    private Integer id;

    @Column(length = 30)
    private String tipo;
}
