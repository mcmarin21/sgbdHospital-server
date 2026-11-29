package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "TipoAlergia")
public class TipoAlergiaEntity {

    @Id
    @Column(name = "id_tipo_alergia")
    private Integer id;

    @NotNull
    @Column(length = 30)
    private String tipo;

}