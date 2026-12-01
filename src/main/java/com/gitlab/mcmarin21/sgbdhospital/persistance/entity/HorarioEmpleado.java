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
@Table(name = "horario_empleado", schema = "dbo")
public class HorarioEmpleado {
    @EmbeddedId
    private HorarioEmpleadoId id;

    @MapsId("idEmpleado")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_empleado", nullable = false)
    private Empleado idEmpleado;

    @MapsId("idHorario")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_horario", nullable = false)
    private Horario idHorario;

    @Column(name = "activo", nullable = false)
    private Boolean activo;


}