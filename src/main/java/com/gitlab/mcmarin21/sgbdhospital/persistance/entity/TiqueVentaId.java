package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serial;
import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class TiqueVentaId implements Serializable {
    @Serial
    private static final long serialVersionUID = 5526249642923664831L;
    @Column(name = "id_tique", nullable = false)
    private Integer idTique;

    @Column(name = "id_venta", nullable = false)
    private Integer idVenta;


}