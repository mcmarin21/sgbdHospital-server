package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "venta", schema = "dbo")
public class Venta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta", nullable = false)
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "id_servicio")
    private Servicio idServicio;

    @ManyToOne
    @JoinColumn(name = "id_producto")
    private Producto idProducto;

    @Column(name = "nombre", length = 50)
    private String nombre;

    @Column(name = "ape_pat", length = 50)
    private String apePat;

    @Column(name = "ape_mat", length = 50)
    private String apeMat;

    @Column(name = "tel_cliente", length = 15)
    private String telCliente;

    @Column(name = "curp", length = 18)
    private String curp;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @ManyToMany(mappedBy = "ventas")
    private Set<Tique> tiques = new LinkedHashSet<>();


}