package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name="TipoSangre")
public class TipoSangreEntity {

    @Id
    @Column(name = "id_tipo_sangre")
    private Integer id;

    @NotNull
    @Length(max = 3)
    private String tipo;

}
