package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "Direccion")
public class DireccionEntity {

    @Id
    @Column(name = "id_direccion")
    private Integer id;

    @NotNull
    @Column(name = "codigo_p",length = 5)
    private String codigoP;

    @NotNull
    @Column(length = 40)
    private String calle;

    @NotNull
    @Column(length = 4)
    private String numExt;

    @Column(length = 4)
    private String numInt;

    @NotNull
    @Column(length = 30)
    private String localidad;

    @NotNull
    @Column(length = 20)
    private String municipio;

    @NotNull
    @Column(length = 20)
    private String entidadFed;
}
