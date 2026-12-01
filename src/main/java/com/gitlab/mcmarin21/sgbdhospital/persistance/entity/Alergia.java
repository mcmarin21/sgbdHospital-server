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
@Table(name = "alergia", schema = "dbo")
public class Alergia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_alergia", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_alergia", nullable = false)
    private TipoAlergia idTipoAlergia;

    @Column(name = "alergia", nullable = false, length = 30)
    private String alergia;

    @ManyToMany
    @JoinTable(name = "alergia_paciente", schema = "dbo",
            joinColumns = @JoinColumn(name = "id_alergia"),
            inverseJoinColumns = @JoinColumn(name = "curp"))
    private Set<Paciente> pacientes = new LinkedHashSet<>();


}