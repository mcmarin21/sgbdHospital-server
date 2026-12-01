package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "usuario", schema = "dbo")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario", nullable = false)
    private Integer id;

    @Column(name = "contrasena", nullable = false, length = 20)
    private String contrasena;

    @Column(name = "nombre", nullable = false, length = 50)
    private String nombre;

    @Column(name = "ape_pat", nullable = false, length = 50)
    private String apePat;

    @Column(name = "ape_mat", nullable = false, length = 50)
    private String apeMat;

    @OneToOne(mappedBy = "idUsuario")
    private Empleado empleado;

    @OneToOne(mappedBy = "idUsuario")
    private Paciente paciente;


}