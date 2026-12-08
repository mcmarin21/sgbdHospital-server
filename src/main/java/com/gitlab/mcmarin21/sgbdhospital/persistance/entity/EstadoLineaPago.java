package com.gitlab.mcmarin21.sgbdhospital.persistance.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "estado_linea_pago", schema = "dbo")
public class EstadoLineaPago {
    // Código fijo de una letra (P, G, R, C, V): no es autoincremental.
    @Id
    @Column(name = "id_estado", nullable = false, length = 1)
    private Character id;

    @Size(max = 15)
    @NotNull
    @Column(name = "estado", nullable = false, length = 15)
    private String estado;
}