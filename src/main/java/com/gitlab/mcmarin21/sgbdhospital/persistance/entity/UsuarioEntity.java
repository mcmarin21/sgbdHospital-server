package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;

@Entity(name = "Usuario")
public class UsuarioEntity {

    @Id
    @Column(name = "id_usuario")
    private int id;

    @NotNull
    private String contrasena;

    @NotNull
    private String nombre;

    @NotNull
    private String apePat;

    @NotNull
    private String apeMat;
}
