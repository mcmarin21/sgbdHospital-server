package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.sql.Date;

@Entity(name = "DiasInhabiles")
public class DiasInhabilesEntity {

    @Id
    @Column(name = "idDiasIn")
    private int id;

    @Column(nullable = false)
    private Date fInicio;

    @Column(nullable = false)
    private Date fFin;

}
