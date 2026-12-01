package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.sql.Timestamp;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "cita", schema = "dbo")
public class Cita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cita", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cedula_profesional", nullable = false)
    private Doctor cedulaProfesional;

    @ManyToOne(optional = false)
    @JoinColumn(name = "curp", nullable = false)
    private Paciente curp;

    @Column(name = "fecha", nullable = false)
    private Timestamp fecha;

    @Column(name = "f_agendada", nullable = false)
    private Timestamp fAgendada;

    @OneToMany(mappedBy = "idCita")
    private Set<LineaPago> lineaPagos = new LinkedHashSet<>();

    @OneToMany(mappedBy = "idCita")
    private Set<Receta> recetas = new LinkedHashSet<>();
    @NotNull
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_estado_cita", nullable = false)
    private EstadoCita idEstadoCita;


}