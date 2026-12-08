package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import com.gitlab.mcmarin21.sgbdhospital.persistance.converter.TurnoConverter;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "horario", schema = "dbo")
public class Horario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_horario", nullable = false)
    private Integer id;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "dia", nullable = false, length = 10)
    private String dia;

    @Convert(converter = TurnoConverter.class)
    @Column(name = "turno", nullable = false, length = 1)
    private Turno turno;

    @OneToMany(mappedBy = "idHorario")
    private Set<HorarioEmpleado> horarioEmpleados = new LinkedHashSet<>();


}