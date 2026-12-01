package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "estado_linea_pago", schema = "dbo")
public class EstadoLineaPago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_estado", nullable = false)
    private Character id;

    @Size(max = 15)
    @NotNull
    @Column(name = "estado", nullable = false, length = 15)
    private String estado;

    @OneToMany
    @JoinColumn(name = "id_receta")
    private Set<Tratamiento> tratamientos = new LinkedHashSet<>();


}