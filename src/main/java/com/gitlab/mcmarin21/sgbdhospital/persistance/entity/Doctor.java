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
@Table(name = "doctor", schema = "dbo", uniqueConstraints = {@UniqueConstraint(name = "UC_doctor_empleado",
        columnNames = {"id_empleado"})})
public class Doctor {
    @Id
    @Column(name = "cedula_profesional", nullable = false, length = 8)
    private String cedulaProfesional;

    @OneToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_consultorio", nullable = false)
    private Consultorio idConsultorio;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_especialidad", nullable = false)
    private Especialidad idEspecialidad;

    @OneToMany(mappedBy = "cedulaProfesional")
    private Set<Cita> citas = new LinkedHashSet<>();


}