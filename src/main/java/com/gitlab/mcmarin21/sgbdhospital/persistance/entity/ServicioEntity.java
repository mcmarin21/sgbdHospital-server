package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Entity(name = "Servicio")
public class ServicioEntity {

    @Id
    @Column(name = "idServicio")
    private int id;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idTipoServicio")
    private TipoServicioEntity tipoServicio;

    @NotNull
    @Length(max = 50)
    private String nombre;

    @NotNull
    @Column(precision = 6, scale = 2)
    private BigDecimal precio;

}
