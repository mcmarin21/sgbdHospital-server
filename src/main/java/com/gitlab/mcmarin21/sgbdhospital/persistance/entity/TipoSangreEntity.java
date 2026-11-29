package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name="TipoSangre")
public class TipoSangreEntity {

    @Id
    @Column(name = "id_tipo_sangre")
    private Integer id;

    @NotNull
    @Column(length = 3)
    private String tipo;

}
