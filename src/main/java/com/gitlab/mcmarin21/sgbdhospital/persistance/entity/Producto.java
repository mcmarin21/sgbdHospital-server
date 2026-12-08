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
@Table(name = "producto", schema = "dbo")
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_producto", nullable = false)
    private TipoProducto idTipoProducto;

    @Column(name = "nombre", nullable = false, length = 50)
    private String nombre;

    @Column(name = "precio", nullable = false, precision = 6, scale = 2)
    private BigDecimal precio;

    @Column(name = "fabricante", nullable = false, length = 30)
    private String fabricante;

    /** Suma de las existencias de sus lotes: la mantiene el trigger tr_lote_producto_existencias. */
    @Column(name = "existencias", nullable = false, updatable = false)
    private Integer existencias;

    @OneToMany(mappedBy = "idProducto")
    private Set<Venta> ventas = new LinkedHashSet<>();


}