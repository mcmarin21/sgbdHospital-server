package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "tique_venta", schema = "dbo")
public class TiqueVenta {
    @EmbeddedId
    private TiqueVentaId id;

    @MapsId("idTique")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tique", nullable = false)
    private Tique idTique;

    @MapsId("idVenta")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_venta", nullable = false)
    private Venta idVenta;


}