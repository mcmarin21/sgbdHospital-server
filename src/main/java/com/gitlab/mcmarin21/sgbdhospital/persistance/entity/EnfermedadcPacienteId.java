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
public class EnfermedadcPacienteId implements Serializable {
    @Serial
    private static final long serialVersionUID = 8864231943349110758L;
    @Column(name = "id_enfermedadc", nullable = false)
    private Integer idEnfermedadc;

    @Column(name = "curp", nullable = false, length = 18)
    private String curp;


}