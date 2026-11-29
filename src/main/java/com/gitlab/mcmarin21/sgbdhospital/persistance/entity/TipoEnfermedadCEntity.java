package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "TipoEnfermedad")
public class TipoEnfermedadCEntity {

    @Id
    @Column(name = "id_tipo_enfermedadc")
    private Integer id;

    @NotNull
    @Column(length = 30)
    private String tipo;
}
