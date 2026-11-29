package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

import java.sql.Date;

@Entity(name = "DiasInhabiles")
public class DiasInhabilesEntity {

    @Id
    @Column(name = "idDiasIn")
    private int id;

    @NotNull
    private Date fInicio;

    @NotNull
    private Date fFin;

}
