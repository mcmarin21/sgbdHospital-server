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
@Table(name = "enfermedadc_paciente", schema = "dbo")
public class EnfermedadcPaciente {
    @EmbeddedId
    private EnfermedadcPacienteId id;

    @MapsId("idEnfermedadc")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_enfermedadc", nullable = false)
    private EnfermedadCronica idEnfermedadc;

    @MapsId("curp")
    @ManyToOne(optional = false)
    @JoinColumn(name = "curp", nullable = false)
    private Paciente curp;


}