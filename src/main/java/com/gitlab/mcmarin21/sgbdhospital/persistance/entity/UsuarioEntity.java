package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "Usuario")
public class UsuarioEntity {

    @Id
    @Column(name = "id_usuario")
    private int id;

    @NotNull
    @Length(max = 20)
    private String contrasena;

    @NotNull
    @Length(max = 50)
    private String nombre;

    @NotNull
    @Length(max = 50)
    private String apePat;

    @NotNull
    @Length(max = 50)
    private String apeMat;
}
