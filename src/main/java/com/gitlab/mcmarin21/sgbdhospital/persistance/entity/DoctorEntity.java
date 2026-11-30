package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity(name = "Doctor")
public class DoctorEntity {

    @Id
    @Column(length = 8)
    private String cedulaProfesional;

    @NotNull
    @OneToOne
    @JoinColumn(name = "idEmpleado")
    private EmpleadoEntity empleado;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idConsultorio")
    private ConsultorioEntity consultorio;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idEspecialidad")
    private EspecialidadEntity especialidad;
}
