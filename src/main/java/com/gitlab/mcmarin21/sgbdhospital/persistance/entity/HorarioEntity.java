package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.sql.Time;

@Entity(name = "Horario")
public class HorarioEntity {

    @Id
    @Column(name = "idHorario")
    private int id;

    @NotNull
    private Time horaInicio;

    @NotNull
    private Time horaFin;

    @NotNull
    @Length(max = 10)
    private String dia;
}
