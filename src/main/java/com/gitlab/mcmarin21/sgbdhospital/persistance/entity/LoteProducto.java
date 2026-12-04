package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Lote de un producto en el almacén (RF 1.1.4); f_caducidad es null en insumos que no caducan. */
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "lote_producto", schema = "dbo")
public class LoteProducto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lote", nullable = false)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto", nullable = false)
    private Producto idProducto;

    @Column(name = "lote", nullable = false, length = 30)
    private String lote;

    @Column(name = "f_caducidad")
    private LocalDate fCaducidad;

    @Column(name = "existencias", nullable = false)
    private Integer existencias;

    @Column(name = "f_recepcion", nullable = false)
    private LocalDateTime fRecepcion;
}
