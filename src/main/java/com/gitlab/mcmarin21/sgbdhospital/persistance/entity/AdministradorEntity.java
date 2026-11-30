package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity(name = "Administrador")
public class AdministradorEntity {

    @Id
    @Column(name = "idAdministrador")
    private int id;

    @NotNull
    @OneToOne
    @JoinColumn(name = "idEmpleado")
    private EmpleadoEntity empleado;

}
