package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "recepcionista", schema = "dbo", uniqueConstraints = {@UniqueConstraint(name = "UC_recepcionista_empleado",
        columnNames = {"id_empleado"})})
public class Recepcionista {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_recepcionista", nullable = false)
    private Integer id;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;

    @Column(name = "ventanilla", nullable = false)
    private Integer ventanilla;

    @OneToMany(mappedBy = "idRecepcionista")
    private Set<Tique> tiques = new LinkedHashSet<>();


}