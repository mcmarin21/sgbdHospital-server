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
@Table(name = "tipo_producto", schema = "dbo")
public class TipoProducto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_producto", nullable = false)
    private Integer id;

    @Column(name = "tipo_producto", nullable = false, length = 20)
    private String tipoProducto;

    @OneToMany(mappedBy = "idTipoProducto")
    private Set<Producto> productos = new LinkedHashSet<>();


}