package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
@Table(name = "estado_cita", schema = "dbo")
public class EstadoCita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado_cita", nullable = false)
    private Integer id;

    @Size(max = 30)
    @NotNull
    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @OneToMany(mappedBy = "idEstadoCita")
    private Set<Cita> citas = new LinkedHashSet<>();

    @OneToMany
    @JoinColumn(name = "id_cita")
    private Set<LineaPago> lineaPagos = new LinkedHashSet<>();


}