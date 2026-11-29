package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "Direccion")
public class DireccionEntity {

    @Id
    @Column(name = "id_direccion")
    private Integer id;

    @Column(length = 5)
    private String codigoP;

    private String calle;

    private String numExt;

    private String numInt;

    private String municipio;

    private String localidad;

    private String entidadFed;
}
