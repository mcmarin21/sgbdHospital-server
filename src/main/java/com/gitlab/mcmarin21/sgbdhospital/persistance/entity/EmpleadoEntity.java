package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.sql.Date;

@Entity(name = "Empleado")
public class EmpleadoEntity {

    @Id
    @Column(name = "idEmpleado")
    private int id;

    @NotNull
    @OneToOne
    @JoinColumn(name = "idUsuario")
    private UsuarioEntity usuario;

    @NotNull
    private Date fContratacion;

    @NotNull
    @Length(max = 18)
    @Column(name = "CURP_empl")
    private String CURP;

    @NotNull
    private boolean activo;

}
