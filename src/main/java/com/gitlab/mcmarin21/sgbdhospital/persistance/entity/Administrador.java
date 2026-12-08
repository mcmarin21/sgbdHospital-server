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
@Table(name = "administrador", schema = "dbo", uniqueConstraints = {@UniqueConstraint(name = "UC_administrador_empleado",
        columnNames = {"id_empleado"})})
public class Administrador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_administrador", nullable = false)
    private Integer id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;


}