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
public class AlergiaPacienteId implements Serializable {
    @Serial
    private static final long serialVersionUID = -6253247844339137519L;
    @Column(name = "id_alergia", nullable = false)
    private Integer idAlergia;

    @Column(name = "curp", nullable = false, length = 18)
    private String curp;


}