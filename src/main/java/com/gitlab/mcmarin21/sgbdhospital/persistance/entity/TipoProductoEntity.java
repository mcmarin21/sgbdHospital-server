package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "TipoProducto")
public class TipoProductoEntity {

    @Id
    @Column(name = "idTipoProducto")
    private int id;

    @NotNull
    @Column(length = 20)
    private String tipoProducto;
}
