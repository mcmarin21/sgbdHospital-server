package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "EnfermedadCronica")
public class EnfermedadCronicaEntity {

    @Id
    @Column(name = "idEnfermedadc")
    private int id;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idTipoEnfermedadc")
    private TipoEnfermedadCEntity tipoEnfermedadC;

    @NotNull
    @Length(max = 30)
    private String enfermedadc;

}
