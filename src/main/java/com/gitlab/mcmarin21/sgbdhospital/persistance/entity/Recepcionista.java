package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity
public class Recepcionista {

    @Id
    @Column(name = "idRecepcionista")
    private int id;

    @OneToOne
    @JoinColumn(name = "idEmpleado")
    private EmpleadoEntity empleado;

    @NotNull
    private int ventanilla;
}
