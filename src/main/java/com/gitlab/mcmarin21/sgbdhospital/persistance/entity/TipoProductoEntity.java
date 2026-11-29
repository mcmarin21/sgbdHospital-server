package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "TipoProducto")
public class TipoProductoEntity {

    @Id
    @Column(name = "idTipoProducto")
    private int id;

    @NotNull
    @Length(max = 20)
    private String tipoProducto;
}
