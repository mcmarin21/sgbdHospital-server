package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "TipoAlergia")
public class TipoAlergiaEntity {

    @Id
    @Column(name = "id_tipo_alergia")
    private Integer id;

    @Column(length = 30, nullable = false)
    private String tipo;

}