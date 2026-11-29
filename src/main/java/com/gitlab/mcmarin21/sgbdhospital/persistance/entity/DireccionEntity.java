package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "Direccion")
public class DireccionEntity {

    @Id
    @Column(name = "id_direccion")
    private Integer id;

    @NotNull
    @Column(name = "codigo_p",length = 5)
    private String codigoP;

    @NotNull
    @Length(max = 40)
    private String calle;

    @NotNull
    @Length(max = 4)
    private String numExt;

    @Length(max = 4)
    private String numInt;

    @NotNull
    @Length(max = 30)
    private String localidad;

    @NotNull
    @Length(max = 20)
    private String municipio;

    @NotNull
    @Length(max = 20)
    private String entidadFed;
}
