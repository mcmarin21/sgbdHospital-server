package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Length;

@Entity(name = "Alergia")
public class AlergiaEntity {

    @Id
    @Column(name = "idAlergia")
    private int id;

    @NotNull
    @ManyToOne
    @JoinColumn(name = "idTipoAlergia")
    private TipoAlergiaEntity tipoAlergia;

    @NotNull
    @Length(max = 30)
    private String alergia;
}
