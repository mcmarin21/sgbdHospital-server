package com.gitlab.mcmarin21.sgbdhospital.persistance.entity.keys;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode
@Embeddable
public class HorarioEmpleadoKey implements Serializable {

    @Column
    private int idEmpleado;

    @Column
    private int idHorario;
}
