package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import com.gitlab.mcmarin21.sgbdhospital.persistance.enums.EstadoSolDiasIn;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

import java.sql.Date;

@Entity(name = "SolDiasInhabiles")
public class SolDiasInhabilesEntity {

    @Id
    @Column(name = "idSolicitud")
    private int id;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idEmpleado")
    private EmpleadoEntity empleado;

    @NotNull
    private EstadoSolDiasIn estado;

    @NotNull
    private Date fInicio;

    @NotNull
    private Date fFinal;

}