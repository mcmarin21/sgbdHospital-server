package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity(name = "Direccion")
public class DireccionEntity {

    @Id
    @Column(name = "id_direccion")
    private Integer id;

    @Column(name = "codigo_p",length = 5, nullable = false)
    private String codigoP;

    @Column(length = 40, nullable = false)
    private String calle;

    @Column(length = 4, nullable = false)
    private String numExt;

    @Column(length = 4, nullable = false)
    private String numInt;

    @Column(length = 30, nullable = false)
    private String localidad;

    @Column(length = 20, nullable = false)
    private String municipio;

    @Column(length = 20, nullable = false)
    private String entidadFed;
}
