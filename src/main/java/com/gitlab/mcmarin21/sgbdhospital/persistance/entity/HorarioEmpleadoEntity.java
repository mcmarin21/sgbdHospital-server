package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import com.gitlab.mcmarin21.sgbdhospital.persistance.entity.keys.HorarioEmpleadoKey;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;

@Entity(name = "HorarioEmpleado")
public class HorarioEmpleadoEntity {

    @EmbeddedId
    private HorarioEmpleadoKey id;

    @ManyToOne
    @MapsId("idEmpleado")
    @JoinColumn(name = "idEmpleado")
    private EmpleadoEntity empleado;

    @ManyToOne
    @MapsId("idHorario")
    @JoinColumn(name = "idHorario")
    private HorarioEntity horario;

    @NotNull
    private boolean activo;

}
