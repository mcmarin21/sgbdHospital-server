package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "TipoEnfermedad")
public class TipoEnfermedadCEntity {

    @Id
    @Column(name = "id_tipo_enfermedadc")
    private Integer id;

    @NotNull
    @Length(max = 30)
    private String tipo;
}
