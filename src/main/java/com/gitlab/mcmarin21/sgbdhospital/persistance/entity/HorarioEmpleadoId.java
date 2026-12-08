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
public class HorarioEmpleadoId implements Serializable {
    @Serial
    private static final long serialVersionUID = 5040101581079034055L;
    @Column(name = "id_empleado", nullable = false)
    private Integer idEmpleado;

    @Column(name = "id_horario", nullable = false)
    private Integer idHorario;


}