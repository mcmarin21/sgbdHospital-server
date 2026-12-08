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
@Table(name = "direccion", schema = "dbo")
public class Direccion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_direccion", nullable = false)
    private Integer id;

    @Column(name = "codigo_p", nullable = false, length = 5)
    private String codigoP;

    @Column(name = "calle", nullable = false, length = 40)
    private String calle;

    @Column(name = "num_ext", nullable = false, length = 4)
    private String numExt;

    @Column(name = "num_int", length = 4)
    private String numInt;

    @Column(name = "localidad", nullable = false, length = 30)
    private String localidad;

    @Column(name = "municipio", nullable = false, length = 20)
    private String municipio;

    @Column(name = "entidad_fed", nullable = false, length = 20)
    private String entidadFed;

    @OneToMany(mappedBy = "idDireccion")
    private Set<Paciente> pacientes = new LinkedHashSet<>();


}