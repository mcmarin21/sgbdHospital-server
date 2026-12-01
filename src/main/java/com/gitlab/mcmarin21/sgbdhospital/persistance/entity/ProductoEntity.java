package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;

@Entity(name = "Producto")
public class ProductoEntity {

    @Id
    @Column(name = "idProducto")
    private Integer id;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idTipoProducto")
    private TipoProductoEntity tipoProducto;

    @NotNull
    @Length(max = 50)
    private String nombre;

    @NotNull
    @Column(precision = 6, scale = 2)
    private BigDecimal precio;

    @NotNull
    @Length(max = 30)
    private String fabricante;

    @NotNull
    private Integer existencias;
}
