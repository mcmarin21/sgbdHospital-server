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
@Table(name = "alergia_paciente", schema = "dbo")
public class AlergiaPaciente {
    @EmbeddedId
    private AlergiaPacienteId id;

    @MapsId("idAlergia")
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_alergia", nullable = false)
    private Alergia idAlergia;

    @MapsId("curp")
    @ManyToOne(optional = false)
    @JoinColumn(name = "curp", nullable = false)
    private Paciente curp;


}