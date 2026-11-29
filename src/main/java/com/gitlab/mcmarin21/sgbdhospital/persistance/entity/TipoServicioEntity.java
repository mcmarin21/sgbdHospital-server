package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "TipoServicio")
public class TipoServicioEntity {

    @Id
    @Column(name = "idTipoServicio")
    private int id;

    @NotNull
    @Length(max = 20)
    private String tipoServicio;
}
